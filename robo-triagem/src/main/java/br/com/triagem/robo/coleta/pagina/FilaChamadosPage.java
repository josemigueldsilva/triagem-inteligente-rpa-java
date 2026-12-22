package br.com.triagem.robo.coleta.pagina;

import br.com.triagem.robo.dominio.ResumoChamado;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class FilaChamadosPage extends PaginaBase {

    private static final By TABELA = porTestId("tabela-chamados");
    private static final By LINHA = porTestId("linha-chamado");
    private static final By NUMERO = porTestId("numero");
    private static final By TITULO = porTestId("titulo");
    private static final By PROXIMA = porTestId("proxima-pagina");

    public FilaChamadosPage(WebDriver driver, Duration timeout) {
        super(driver, timeout);
    }

    public FilaChamadosPage abrir(String urlPortal) {
        driver.get(urlPortal + "/chamados");
        return this;
    }

    public List<ResumoChamado> lerTodasAsPaginas() {
        List<ResumoChamado> chamados = new ArrayList<>();
        while (true) {
            WebElement tabela = aguardarVisivel(TABELA);
            for (WebElement linha : tabela.findElements(LINHA)) {
                chamados.add(new ResumoChamado(
                        linha.findElement(NUMERO).getText(), linha.findElement(TITULO).getText()));
            }
            List<WebElement> proxima = driver.findElements(PROXIMA);
            if (proxima.isEmpty()) {
                return chamados;
            }
            proxima.get(0).click();
            // Sem esta espera, o robô poderia reler a tabela da página anterior.
            espera.until(ExpectedConditions.stalenessOf(tabela));
        }
    }
}
