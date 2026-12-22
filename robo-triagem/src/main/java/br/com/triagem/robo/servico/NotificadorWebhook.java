package br.com.triagem.robo.servico;

import br.com.triagem.robo.dominio.StatusEnvio;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import br.com.triagem.robo.excecao.MensagemErro;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Envia {@code {"text": "..."}}, formato aceito por webhooks do Slack, Mattermost e Google Chat. */
public class NotificadorWebhook {

    private static final Logger log = LoggerFactory.getLogger(NotificadorWebhook.class);

    private final RestClient http;
    private final String url;
    private final RetentativaService retentativa;

    public NotificadorWebhook(RestClient http, String url, RetentativaService retentativa) {
        this.http = http;
        this.url = url;
        this.retentativa = retentativa;
    }

    /** Nunca lança exceção: um webhook fora do ar não pode interromper a triagem. */
    public StatusEnvio enviar(String mensagem) {
        if (!StringUtils.hasText(url)) {
            return StatusEnvio.NAO_CONFIGURADO;
        }
        try {
            return retentativa.executar("envio do webhook", () -> publicar(mensagem));
        } catch (RuntimeException e) {
            log.atError().addKeyValue("erro", MensagemErro.resumir(e)).log("Webhook de alerta não entregue");
            return StatusEnvio.FALHOU;
        }
    }

    private StatusEnvio publicar(String mensagem) {
        try {
            http.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", mensagem))
                    .retrieve()
                    .toBodilessEntity();
            return StatusEnvio.ENVIADO;
        } catch (RestClientResponseException e) {
            throw new FalhaTemporariaException("webhook respondeu HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            // A URL do webhook costuma conter um segredo, então a mensagem original não vai para o log.
            throw new FalhaTemporariaException("webhook inacessível", e);
        }
    }
}
