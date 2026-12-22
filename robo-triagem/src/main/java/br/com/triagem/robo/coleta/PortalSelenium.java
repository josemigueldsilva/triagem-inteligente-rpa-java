package br.com.triagem.robo.coleta;

import br.com.triagem.robo.coleta.pagina.DetalheChamadoPage;
import br.com.triagem.robo.coleta.pagina.FilaChamadosPage;
import br.com.triagem.robo.coleta.pagina.LoginPage;
import br.com.triagem.robo.config.RoboProperties;
import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.excecao.FalhaPermanenteException;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import br.com.triagem.robo.excecao.MensagemErro;
import java.util.List;
import java.util.function.Function;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Mantém uma sessão autenticada do navegador e a reaproveita entre os chamados.
 * Qualquer falha descarta a sessão: a próxima tentativa sempre começa de um navegador limpo.
 */
@Component
public class PortalSelenium implements PortalChamados {

    private static final Logger log = LoggerFactory.getLogger(PortalSelenium.class);

    private final WebDriverFactory fabrica;
    private final CapturadorEvidencias evidencias;
    private final RoboProperties propriedades;

    private WebDriver driver;
    private boolean autenticado;

    public PortalSelenium(WebDriverFactory fabrica, CapturadorEvidencias evidencias, RoboProperties propriedades) {
        this.fabrica = fabrica;
        this.evidencias = evidencias;
        this.propriedades = propriedades;
    }

    @Override
    public List<ResumoChamado> listarPendentes() {
        return navegar("fila", navegador -> new FilaChamadosPage(navegador, propriedades.selenium().timeout())
                .abrir(propriedades.portal().url())
                .lerTodasAsPaginas());
    }

    @Override
    public ChamadoColetado lerDetalhe(String numero) {
        return navegar(numero, navegador -> new DetalheChamadoPage(navegador, propriedades.selenium().timeout())
                .abrir(propriedades.portal().url(), numero)
                .ler());
    }

    @Override
    public void encerrar() {
        autenticado = false;
        if (driver == null) {
            return;
        }
        try {
            driver.quit();
        } catch (WebDriverException e) {
            log.atDebug().addKeyValue("erro", MensagemErro.resumir(e)).log("O navegador já estava encerrado");
        } finally {
            driver = null;
        }
    }

    private <T> T navegar(String contexto, Function<WebDriver, T> acao) {
        try {
            garantirSessao();
            return acao.apply(driver);
        } catch (WebDriverException | FalhaTemporariaException e) {
            registrarEvidenciaEDescartarSessao(contexto);
            throw new FalhaTemporariaException("Falha de navegação: " + MensagemErro.resumir(e), e);
        } catch (FalhaPermanenteException e) {
            registrarEvidenciaEDescartarSessao(contexto);
            throw e;
        }
    }

    private void garantirSessao() {
        if (driver == null) {
            driver = fabrica.criar();
        }
        if (!autenticado) {
            RoboProperties.Portal portal = propriedades.portal();
            new LoginPage(driver, propriedades.selenium().timeout())
                    .abrir(portal.url())
                    .entrar(portal.usuario(), portal.senha());
            autenticado = true;
            log.info("Login realizado no portal");
        }
    }

    private void registrarEvidenciaEDescartarSessao(String contexto) {
        if (driver != null) {
            evidencias.capturar(driver, contexto);
        }
        encerrar();
    }
}
