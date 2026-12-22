package br.com.triagem.robo.servico;

import br.com.triagem.robo.coleta.PortalChamados;
import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.DecisaoProcessamento;
import br.com.triagem.robo.dominio.ResultadoChamado;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.excecao.MensagemErro;
import br.com.triagem.robo.log.ContextoLog;
import br.com.triagem.robo.log.Etapa;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Leva um chamado da reserva até a conclusão. A falha de um não afeta os demais. */
@Service
public class ProcessadorChamadoService {

    private static final Logger log = LoggerFactory.getLogger(ProcessadorChamadoService.class);

    private final PortalChamados portal;
    private final ControleDuplicidadeService duplicidade;
    private final ClassificacaoService classificacao;
    private final RegistroChamadoService registro;
    private final AlertaService alertas;
    private final RetentativaService retentativa;

    public ProcessadorChamadoService(PortalChamados portal, ControleDuplicidadeService duplicidade,
            ClassificacaoService classificacao, RegistroChamadoService registro, AlertaService alertas,
            RetentativaService retentativa) {
        this.portal = portal;
        this.duplicidade = duplicidade;
        this.classificacao = classificacao;
        this.registro = registro;
        this.alertas = alertas;
        this.retentativa = retentativa;
    }

    public ResultadoChamado processar(ResumoChamado chamado, Long execucaoId) {
        try (var contexto = ContextoLog.chamado(chamado.numero())) {
            DecisaoProcessamento decisao = verificarDuplicidade(chamado, execucaoId);
            if (decisao != DecisaoProcessamento.PROCESSAR) {
                return ResultadoChamado.ignorado(chamado, decisao);
            }

            ResultadoClassificacao resultado;
            try {
                ChamadoColetado coletado = naEtapa(Etapa.COLETA, () -> retentativa.executar(
                        "leitura do chamado", () -> portal.lerDetalhe(chamado.numero())));
                resultado = naEtapa(Etapa.CLASSIFICACAO, () -> classificar(coletado));
                naEtapa(Etapa.PERSISTENCIA, () -> {
                    registro.concluir(coletado, resultado);
                    return null;
                });
            } catch (RuntimeException e) {
                return tratarFalha(chamado, execucaoId, MensagemErro.resumir(e));
            }
            // Fora do try: um problema no alerta não pode transformar um chamado concluído em falha.
            alertas.avaliarClassificacao(execucaoId, chamado.numero(), resultado.classificacao());
            return ResultadoChamado.sucesso(chamado, resultado);
        }
    }

    private DecisaoProcessamento verificarDuplicidade(ResumoChamado chamado, Long execucaoId) {
        try (var etapa = ContextoLog.etapa(Etapa.DUPLICIDADE)) {
            DecisaoProcessamento decisao = duplicidade.reservar(chamado, execucaoId);
            if (decisao != DecisaoProcessamento.PROCESSAR) {
                log.info("Chamado ignorado: {}", decisao);
            }
            return decisao;
        }
    }

    private ResultadoClassificacao classificar(ChamadoColetado coletado) {
        ResultadoClassificacao resultado = classificacao.classificar(coletado);
        log.info("Classificado como {} com prioridade {} (origem {})", resultado.classificacao().categoria(),
                resultado.classificacao().prioridade(), resultado.origem());
        return resultado;
    }

    private ResultadoChamado tratarFalha(ResumoChamado chamado, Long execucaoId, String erro) {
        try (var etapa = ContextoLog.etapa(Etapa.PERSISTENCIA)) {
            registro.registrarFalha(chamado.numero(), erro);
        }
        alertas.alertarFalhaChamado(execucaoId, chamado.numero(), erro);
        return ResultadoChamado.falha(chamado, erro);
    }

    /** Registra o erro ainda dentro do contexto, para o log apontar em que etapa o chamado parou. */
    private static <T> T naEtapa(Etapa etapa, Supplier<T> acao) {
        try (var contexto = ContextoLog.etapa(etapa)) {
            try {
                return acao.get();
            } catch (RuntimeException e) {
                log.atError().addKeyValue("erro", MensagemErro.resumir(e)).setCause(e).log("Chamado não processado");
                throw e;
            }
        }
    }
}
