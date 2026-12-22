package br.com.triagem.robo.config;

import br.com.triagem.robo.ia.ClassificadorGemini;
import br.com.triagem.robo.ia.ClassificadorIa;
import br.com.triagem.robo.ia.ClassificadorMock;
import br.com.triagem.robo.servico.ClassificacaoService;
import br.com.triagem.robo.servico.NotificadorWebhook;
import br.com.triagem.robo.servico.RetentativaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.retry.backoff.Sleeper;
import org.springframework.retry.backoff.ThreadWaitSleeper;
import org.springframework.web.client.RestClient;

@Configuration
public class RoboConfig {

    private static final Duration TIMEOUT_CONEXAO = Duration.ofSeconds(5);

    @Bean
    Clock relogio() {
        return Clock.systemDefaultZone();
    }

    @Bean
    Sleeper pausaEntreTentativas() {
        return new ThreadWaitSleeper();
    }

    /** Ponto único em que IA_MODO decide a implementação; o resto do código só conhece a interface. */
    @Bean
    ClassificacaoService classificacaoService(RoboProperties propriedades, RetentativaService retentativa,
            RestClient.Builder http, ObjectMapper json) {
        RoboProperties.Ia ia = propriedades.ia();
        ClassificadorMock mock = new ClassificadorMock();
        ClassificadorIa principal = switch (ia.modo()) {
            case MOCK -> mock;
            case GEMINI -> criarGemini(ia.gemini(), http, json);
        };
        return new ClassificacaoService(principal, ia.fallbackMock() ? mock : null, retentativa);
    }

    @Bean
    NotificadorWebhook notificadorWebhook(RoboProperties propriedades, RetentativaService retentativa,
            RestClient.Builder http) {
        RoboProperties.Alerta alerta = propriedades.alerta();
        RestClient cliente = http.clone().requestFactory(comTimeout(alerta.timeout())).build();
        return new NotificadorWebhook(cliente, alerta.webhookUrl(), retentativa);
    }

    private ClassificadorGemini criarGemini(RoboProperties.Gemini gemini, RestClient.Builder http, ObjectMapper json) {
        if (gemini.chave() == null || gemini.chave().isBlank()) {
            throw new IllegalStateException(
                    "IA_MODO=gemini exige GEMINI_API_KEY no .env. Para rodar sem chave, use IA_MODO=mock.");
        }
        RestClient cliente = http.clone()
                .baseUrl(gemini.urlBase())
                .defaultHeader("x-goog-api-key", gemini.chave())
                .requestFactory(comTimeout(gemini.timeout()))
                .build();
        return new ClassificadorGemini(cliente, gemini.modelo(), json);
    }

    /** O buffer faz o corpo sair com Content-Length; sem ele iria em chunked, que muitos webhooks não aceitam. */
    private ClientHttpRequestFactory comTimeout(Duration leitura) {
        return new BufferingClientHttpRequestFactory(
                ClientHttpRequestFactoryBuilder.jdk().build(ClientHttpRequestFactorySettings.defaults()
                        .withConnectTimeout(TIMEOUT_CONEXAO)
                        .withReadTimeout(leitura)));
    }
}
