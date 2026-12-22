package br.com.triagem.robo.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.dominio.StatusEnvio;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.retry.backoff.Sleeper;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class NotificadorWebhookTest {

    private static final String URL = "http://webhook/alertas";

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(http).build();
    private final RetentativaService retentativa =
            new RetentativaService(Cenarios.propriedades(), mock(Sleeper.class));

    @Test
    @DisplayName("Envia a mensagem no campo text")
    void enviaMensagem() {
        servidor.expect(requestTo(URL)).andExpect(content().json("{\"text\":\"alerta\"}")).andRespond(withSuccess());

        assertThat(notificador(URL).enviar("alerta")).isEqualTo(StatusEnvio.ENVIADO);
        servidor.verify();
    }

    @Test
    @DisplayName("Webhook fora do ar é repetido e termina como FALHOU, sem lançar exceção")
    void webhookForaDoAr() {
        servidor.expect(times(3), requestTo(URL)).andRespond(withServerError());

        assertThat(notificador(URL).enviar("alerta")).isEqualTo(StatusEnvio.FALHOU);
        servidor.verify();
    }

    @Test
    @DisplayName("Sem URL configurada, nada é enviado")
    void semUrl() {
        assertThat(notificador("").enviar("alerta")).isEqualTo(StatusEnvio.NAO_CONFIGURADO);
    }

    private NotificadorWebhook notificador(String url) {
        return new NotificadorWebhook(http.build(), url, retentativa);
    }
}
