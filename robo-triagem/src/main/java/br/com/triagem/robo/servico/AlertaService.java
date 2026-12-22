package br.com.triagem.robo.servico;

import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.TipoAlerta;
import br.com.triagem.robo.excecao.MensagemErro;
import br.com.triagem.robo.log.ContextoLog;
import br.com.triagem.robo.log.Etapa;
import br.com.triagem.robo.persistencia.Alerta;
import br.com.triagem.robo.persistencia.AlertaRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

/**
 * Regras de alerta: chamado CRITICA, chamado que falhou após as retentativas e execução interrompida.
 * Cada alerta vai para log, tabela e webhook, de modo que um canal fora do ar não esconda o problema.
 */
@Service
public class AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);

    private final AlertaRepository repositorio;
    private final NotificadorWebhook webhook;
    private final Clock relogio;

    public AlertaService(AlertaRepository repositorio, NotificadorWebhook webhook, Clock relogio) {
        this.repositorio = repositorio;
        this.webhook = webhook;
        this.relogio = relogio;
    }

    /** Dispara somente para prioridade CRITICA. */
    public void avaliarClassificacao(Long execucaoId, String numero, Classificacao classificacao) {
        if (classificacao.prioridade() == Prioridade.CRITICA) {
            alertar(execucaoId, numero, TipoAlerta.CHAMADO_CRITICO, "Chamado %s classificado como CRITICA (%s). %s Ação: %s"
                    .formatted(numero, classificacao.categoria(), classificacao.resumoExecutivo(),
                            classificacao.acaoSugerida()));
        }
    }

    public void alertarFalhaChamado(Long execucaoId, String numero, String erro) {
        alertar(execucaoId, numero, TipoAlerta.FALHA_PROCESSAMENTO,
                "Chamado %s não pôde ser processado. Erro: %s".formatted(numero, erro));
    }

    public void alertarFalhaExecucao(Long execucaoId, String erro) {
        alertar(execucaoId, null, TipoAlerta.FALHA_EXECUCAO,
                "Execução %d interrompida. Erro: %s".formatted(execucaoId, erro));
    }

    private void alertar(Long execucaoId, String numero, TipoAlerta tipo, String mensagem) {
        try (var etapa = ContextoLog.etapa(Etapa.ALERTA)) {
            log.atError().addKeyValue("tipoAlerta", tipo).log(mensagem);
            Alerta alerta = new Alerta(execucaoId, numero, tipo, limitar(mensagem), relogio.instant());
            // Grava antes de enviar: se o processo cair no meio, o alerta fica como PENDENTE no banco.
            alerta = salvar(alerta);
            alerta.registrarEnvio(webhook.enviar(mensagem));
            salvar(alerta);
        }
    }

    private Alerta salvar(Alerta alerta) {
        try {
            return repositorio.save(alerta);
        } catch (DataAccessException | TransactionException e) {
            log.atError().addKeyValue("erro", MensagemErro.resumir(e)).log("Alerta não gravado no banco");
            return alerta;
        }
    }

    private static String limitar(String mensagem) {
        return mensagem.length() <= 2000 ? mensagem : mensagem.substring(0, 2000);
    }
}
