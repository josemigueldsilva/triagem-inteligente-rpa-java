package br.com.triagem.robo.coleta.pagina;

import br.com.triagem.robo.excecao.FalhaPermanenteException;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends PaginaBase {

    private static final By USUARIO = By.id("usuario");
    private static final By SENHA = By.id("senha");
    private static final By ENTRAR = porTestId("entrar");
    private static final By ERRO_LOGIN = porTestId("erro-login");

    public LoginPage(WebDriver driver, Duration timeout) {
        super(driver, timeout);
    }

    public LoginPage abrir(String urlPortal) {
        driver.get(urlPortal + "/login");
        aguardarVisivel(USUARIO);
        return this;
    }

    /** Credencial recusada é falha permanente: insistir só serviria para bloquear o usuário. */
    public void entrar(String usuario, String senha) {
        driver.findElement(USUARIO).sendKeys(usuario);
        driver.findElement(SENHA).sendKeys(senha);
        driver.findElement(ENTRAR).click();

        espera.until(ExpectedConditions.or(
                ExpectedConditions.not(ExpectedConditions.urlContains("/login")),
                ExpectedConditions.visibilityOfElementLocated(ERRO_LOGIN)));
        if (!driver.findElements(ERRO_LOGIN).isEmpty()) {
            throw new FalhaPermanenteException("O portal recusou o usuário ou a senha do robô");
        }
    }
}
