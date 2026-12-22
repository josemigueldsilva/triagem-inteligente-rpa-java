package br.com.triagem.robo.servico;

import br.com.triagem.robo.config.RoboProperties;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import br.com.triagem.robo.excecao.MensagemErro;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.backoff.Sleeper;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;

/** Repete a operação com backoff exponencial, mas somente quando a falha é temporária. */
@Service
public class RetentativaService {

    private static final Logger log = LoggerFactory.getLogger(RetentativaService.class);

    private final RetryTemplate retryTemplate;
    private final int maxTentativas;

    public RetentativaService(RoboProperties propriedades, Sleeper sleeper) {
        RoboProperties.Retentativa config = propriedades.retentativa();
        this.maxTentativas = config.maxTentativas();

        ExponentialBackOffPolicy backoff = new ExponentialBackOffPolicy();
        backoff.setInitialInterval(config.esperaInicial().toMillis());
        backoff.setMultiplier(config.multiplicador());
        backoff.setMaxInterval(config.esperaMaxima().toMillis());
        backoff.setSleeper(sleeper);

        this.retryTemplate = new RetryTemplate();
        this.retryTemplate.setBackOffPolicy(backoff);
        this.retryTemplate.setRetryPolicy(
                new SimpleRetryPolicy(maxTentativas, Map.of(FalhaTemporariaException.class, true)));
    }

    /** Devolve o resultado da operação ou relança a última falha quando as tentativas se esgotam. */
    public <T> T executar(String operacao, Supplier<T> acao) {
        return retryTemplate.execute(contexto -> {
            int tentativa = contexto.getRetryCount() + 1;
            try {
                return acao.get();
            } catch (FalhaTemporariaException e) {
                log.atWarn().addKeyValue("erro", MensagemErro.resumir(e))
                        .log("Tentativa {} de {} falhou: {}", tentativa, maxTentativas, operacao);
                throw e;
            }
        });
    }
}
