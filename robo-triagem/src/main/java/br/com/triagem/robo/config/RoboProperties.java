package br.com.triagem.robo.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Toda a configuração do robô em um só lugar, validada na inicialização. */
@Validated
@ConfigurationProperties("robo")
public record RoboProperties(
        @Valid @NotNull Portal portal,
        @Valid @NotNull Selenium selenium,
        @Valid @NotNull Retentativa retentativa,
        @Valid @NotNull Duplicidade duplicidade,
        @Valid @NotNull Ia ia,
        @Valid @NotNull Alerta alerta,
        @Valid @NotNull Relatorio relatorio) {

    public record Portal(@NotBlank String url, @NotBlank String usuario, @NotBlank String senha) {
    }

    public record Selenium(
            boolean headless,
            @NotNull Duration timeout,
            String binarioChrome,
            String chromedriver,
            List<String> argumentosExtras,
            @NotNull Path diretorioEvidencias) {
    }

    public record Retentativa(
            @Min(1) int maxTentativas,
            @NotNull Duration esperaInicial,
            @DecimalMin("1.0") double multiplicador,
            @NotNull Duration esperaMaxima) {
    }

    public record Duplicidade(@NotNull Duration expiracaoProcessamento) {
    }

    public record Ia(@NotNull ModoIa modo, boolean fallbackMock, @Valid @NotNull Gemini gemini) {
    }

    public record Gemini(@NotBlank String urlBase, @NotBlank String modelo, String chave, @NotNull Duration timeout) {
    }

    public record Alerta(String webhookUrl, @NotNull Duration timeout) {
    }

    public record Relatorio(@NotNull Path diretorio) {
    }

    public enum ModoIa { MOCK, GEMINI }
}
