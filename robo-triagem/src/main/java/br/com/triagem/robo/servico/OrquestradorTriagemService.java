package br.com.triagem.robo.servico;

import br.com.triagem.robo.coleta.PortalChamados;
import br.com.triagem.robo.dominio.ResultadoChamado;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.dominio.ResumoExecucao;
import br.com.triagem.robo.excecao.MensagemErro;
import br.com.triagem.robo.log.ContextoLog;
import br.com.triagem.robo.log.Etapa;
import br.com.triagem.robo.persistencia.Execucao;
import br.com.triagem.robo.persistencia.ExecucaoRepository;
import br.com.triagem.robo.relatorio.RelatorioPdfService;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Conduz uma execução completa: ler a fila, processar cada chamado, gerar o relatório e fechar os totais. */
@Service
public class OrquestradorTriagemService {

    private static final Logger log = LoggerFactory.getLogger(OrquestradorTriagemService.class);

    private final PortalChamados portal;
    private final ProcessadorChamadoService processador;
    private final RetentativaService retentativa;
    private final AlertaService alertas;
    private final RelatorioPdfService relatorio;
    private final ExecucaoRepository execucoes;
    private final Clock relogio;

    public OrquestradorTriagemService(PortalChamados portal, ProcessadorChamadoService processador,
            RetentativaService retentativa, AlertaService alertas, RelatorioPdfService relatorio,
            ExecucaoRepository execucoes, Clock relogio) {
        this.portal = portal;
        this.processador = processador;
        this.retentativa = retentativa;
        this.alertas = alertas;
        this.relatorio = relatorio;
        this.execucoes = execucoes;
        this.relogio = relogio;
    }

    public ResumoExecucao executar() {
        Execucao execucao = execucoes.save(new Execucao(relogio.instant()));
        try (var etapa = ContextoLog.etapa(Etapa.INICIO)) {
            log.info("Execução {} iniciada", execucao.getId());
        }

        List<ResumoChamado> fila = List.of();
        List<ResultadoChamado> resultados = new ArrayList<>();
        String erroFatal = null;
        try {
            fila = lerFila();
            for (ResumoChamado chamado : fila) {
                resultados.add(processador.processar(chamado, execucao.getId()));
            }
        } catch (RuntimeException e) {
            erroFatal = MensagemErro.resumir(e);
            try (var etapa = ContextoLog.etapa(Etapa.FIM)) {
                log.atError().addKeyValue("erro", erroFatal).setCause(e).log("Execução interrompida");
            }
            alertas.alertarFalhaExecucao(execucao.getId(), erroFatal);
        } finally {
            portal.encerrar();
        }

        ResumoExecucao resumo = ResumoExecucao.consolidar(execucao.getId(), execucao.getIniciadaEm(),
                relogio.instant(), fila.size(), resultados, erroFatal);
        execucao.finalizar(resumo, gerarRelatorio(resumo));
        execucoes.save(execucao);

        try (var etapa = ContextoLog.etapa(Etapa.FIM)) {
            log.info("Execução {} {}: lidos={}, sucesso={}, falha={}, ignorados={}", resumo.execucaoId(),
                    resumo.status(), resumo.totalLido(), resumo.totalSucesso(), resumo.totalFalha(),
                    resumo.totalIgnorado());
        }
        return resumo;
    }

    private List<ResumoChamado> lerFila() {
        try (var etapa = ContextoLog.etapa(Etapa.COLETA)) {
            List<ResumoChamado> fila = retentativa.executar("leitura da fila", portal::listarPendentes);
            log.info("{} chamados pendentes na fila", fila.size());
            return fila;
        }
    }

    /** Sem relatório, a triagem continua válida: os dados já estão no banco. */
    private String gerarRelatorio(ResumoExecucao resumo) {
        try (var etapa = ContextoLog.etapa(Etapa.RELATORIO)) {
            try {
                String caminho = relatorio.gerar(resumo).toString();
                log.info("Relatório gerado em {}", caminho);
                return caminho;
            } catch (RuntimeException e) {
                log.atError().addKeyValue("erro", MensagemErro.resumir(e)).setCause(e).log("Relatório não gerado");
                return null;
            }
        }
    }
}
