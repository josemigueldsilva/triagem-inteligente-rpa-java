package br.com.triagem.robo.coleta;

import br.com.triagem.robo.config.RoboProperties;
import java.io.File;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class WebDriverFactory {

    private static final Duration TIMEOUT_CARGA_PAGINA = Duration.ofSeconds(30);

    private final RoboProperties.Selenium propriedades;

    public WebDriverFactory(RoboProperties propriedades) {
        this.propriedades = propriedades.selenium();
    }

    public WebDriver criar() {
        ChromeOptions opcoes = new ChromeOptions();
        opcoes.addArguments("--window-size=1366,900", "--lang=pt-BR");
        if (propriedades.headless()) {
            opcoes.addArguments("--headless=new");
        }
        if (propriedades.argumentosExtras() != null) {
            opcoes.addArguments(propriedades.argumentosExtras());
        }
        if (StringUtils.hasText(propriedades.binarioChrome())) {
            opcoes.setBinary(propriedades.binarioChrome());
        }

        ChromeDriverService.Builder servico = new ChromeDriverService.Builder();
        if (StringUtils.hasText(propriedades.chromedriver())) {
            servico.usingDriverExecutable(new File(propriedades.chromedriver()));
        }

        WebDriver driver = new ChromeDriver(servico.build(), opcoes);
        driver.manage().timeouts().pageLoadTimeout(TIMEOUT_CARGA_PAGINA);
        return driver;
    }
}
