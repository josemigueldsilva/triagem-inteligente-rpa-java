package br.com.triagem.portal;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class PortalController {

    private final ChamadoRepositorio repositorio;
    private final PortalProperties propriedades;

    public PortalController(ChamadoRepositorio repositorio, PortalProperties propriedades) {
        this.repositorio = repositorio;
        this.propriedades = propriedades;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/chamados";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/chamados")
    public String fila(@RequestParam(defaultValue = "1") int pagina, Model modelo) {
        List<Chamado> pendentes = repositorio.listarPendentes();
        int tamanho = propriedades.itensPorPagina();
        int totalPaginas = Math.max(1, (pendentes.size() + tamanho - 1) / tamanho);
        int paginaAtual = Math.min(Math.max(pagina, 1), totalPaginas);
        int inicio = (paginaAtual - 1) * tamanho;

        modelo.addAttribute("chamados",
                pendentes.subList(inicio, Math.min(inicio + tamanho, pendentes.size())));
        modelo.addAttribute("totalPendentes", pendentes.size());
        modelo.addAttribute("pagina", paginaAtual);
        modelo.addAttribute("totalPaginas", totalPaginas);
        modelo.addAttribute("atrasoMs", propriedades.atrasoRenderizacaoMs());
        return "chamados";
    }

    @GetMapping("/chamados/{numero}")
    public String detalhe(@PathVariable String numero, Model modelo) {
        modelo.addAttribute("chamado", repositorio.buscarPorNumero(numero)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return "detalhe";
    }
}
