package br.com.triagem.robo.coleta.pagina;

import br.com.triagem.robo.dominio.ChamadoColetado;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class DetalheChamadoPage extends PaginaBase {

    private static final By DETALHE = porTestId("detalhe-chamado");

    public DetalheChamadoPage(WebDriver driver, Duration timeout) {
        super(driver, timeout);
    }

    public DetalheChamadoPage abrir(String urlPortal, String numero) {
        driver.get(urlPortal + "/chamados/" + numero);
        return this;
    }

    public ChamadoColetado ler() {
        WebElement detalhe = aguardarVisivel(DETALHE);
        return new ChamadoColetado(
                texto(detalhe, "numero"),
                texto(detalhe, "titulo"),
                texto(detalhe, "solicitante"),
                texto(detalhe, "setor"),
                texto(detalhe, "descricao"));
    }

    private String texto(WebElement detalhe, String testId) {
        return detalhe.findElement(porTestId(testId)).getText().strip();
    }
}
