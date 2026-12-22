package br.com.triagem.robo.coleta;

import br.com.triagem.robo.config.RoboProperties;
import br.com.triagem.robo.excecao.MensagemErro;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Salva a tela no momento da falha. Nunca lança exceção, para não esconder o erro original. */
@Component
public class CapturadorEvidencias {

    private static final Logger log = LoggerFactory.getLogger(CapturadorEvidencias.class);
    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final Path diretorio;
    private final Clock relogio;

    public CapturadorEvidencias(RoboProperties propriedades, Clock relogio) {
        this.diretorio = propriedades.selenium().diretorioEvidencias();
        this.relogio = relogio;
    }

    public Optional<Path> capturar(WebDriver driver, String contexto) {
        if (!(driver instanceof TakesScreenshot camera)) {
            return Optional.empty();
        }
        try {
            byte[] imagem = camera.getScreenshotAs(OutputType.BYTES);
            Files.createDirectories(diretorio);
            String nome = "%s_%s.png".formatted(
                    LocalDateTime.now(relogio).format(CARIMBO), contexto.replaceAll("[^A-Za-z0-9-]", "_"));
            Path arquivo = Files.write(diretorio.resolve(nome), imagem);
            log.warn("Evidência da falha salva em {}", arquivo);
            return Optional.of(arquivo);
        } catch (IOException | WebDriverException e) {
            log.atWarn().addKeyValue("erro", MensagemErro.resumir(e)).log("Não foi possível salvar a evidência");
            return Optional.empty();
        }
    }
}
