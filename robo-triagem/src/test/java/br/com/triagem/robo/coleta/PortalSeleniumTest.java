package br.com.triagem.robo.coleta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

class PortalSeleniumTest {

    @TempDir
    private Path diretorio;

    private final WebDriver driver = mock(WebDriver.class, withSettings().extraInterfaces(TakesScreenshot.class));
    private final WebDriverFactory fabrica = mock(WebDriverFactory.class);

    @Test
    @DisplayName("Falha de navegação salva o screenshot, fecha o navegador e vira falha temporária")
    void salvaEvidencia() throws Exception {
        when(fabrica.criar()).thenReturn(driver);
        doThrow(new WebDriverException("net::ERR_CONNECTION_REFUSED")).when(driver).get(anyString());
        when(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES)).thenReturn(new byte[] {1, 2, 3});

        assertThatThrownBy(() -> portal().lerDetalhe("CH-1"))
                .isInstanceOf(FalhaTemporariaException.class)
                .hasMessageContaining("ERR_CONNECTION_REFUSED");

        verify(driver).quit();
        try (var arquivos = Files.list(diretorio)) {
            assertThat(arquivos).singleElement()
                    .satisfies(arquivo -> assertThat(arquivo.getFileName().toString()).endsWith("_CH-1.png"));
        }
    }

    @Test
    @DisplayName("Falha ao tirar o screenshot não esconde o erro original")
    void screenshotIndisponivel() {
        when(fabrica.criar()).thenReturn(driver);
        doThrow(new WebDriverException("navegador caiu")).when(driver).get(anyString());
        when(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES))
                .thenThrow(new WebDriverException("sem janela"));

        assertThatThrownBy(() -> portal().listarPendentes()).hasMessageContaining("navegador caiu");
    }

    @Test
    @DisplayName("Depois de uma falha, a nova tentativa abre outro navegador")
    void sessaoNovaAposFalha() {
        when(fabrica.criar()).thenReturn(driver);
        doThrow(new WebDriverException("timeout")).when(driver).get(anyString());
        when(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES)).thenReturn(new byte[] {1});
        PortalSelenium portal = portal();

        assertThatThrownBy(portal::listarPendentes).isInstanceOf(FalhaTemporariaException.class);
        assertThatThrownBy(portal::listarPendentes).isInstanceOf(FalhaTemporariaException.class);

        verify(fabrica, times(2)).criar();
    }

    private PortalSelenium portal() {
        var propriedades = Cenarios.propriedades(diretorio);
        return new PortalSelenium(fabrica, new CapturadorEvidencias(propriedades, Cenarios.RELOGIO), propriedades);
    }
}
