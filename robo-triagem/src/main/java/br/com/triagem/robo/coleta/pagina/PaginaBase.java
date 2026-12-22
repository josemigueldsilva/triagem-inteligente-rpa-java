package br.com.triagem.robo.coleta.pagina;

import br.com.triagem.robo.excecao.FalhaTemporariaException;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Base dos Page Objects: concentra os waits explícitos e a detecção da tela de erro do portal. */
abstract class PaginaBase {

    private static final By ERRO_PORTAL = porTestId("erro-portal");

    protected final WebDriver driver;
    protected final WebDriverWait espera;

    protected PaginaBase(WebDriver driver, Duration timeout) {
        this.driver = driver;
        this.espera = new WebDriverWait(driver, timeout);
    }

    protected static By porTestId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    /** Espera o elemento ficar visível, mas desiste na hora se o portal mostrar a tela de erro. */
    protected WebElement aguardarVisivel(By localizador) {
        return espera.until(navegador -> {
            List<WebElement> erros = navegador.findElements(ERRO_PORTAL);
            if (!erros.isEmpty()) {
                throw new FalhaTemporariaException("o portal exibiu \"" + erros.get(0).getText() + "\"");
            }
            return ExpectedConditions.visibilityOfElementLocated(localizador).apply(navegador);
        });
    }
}
