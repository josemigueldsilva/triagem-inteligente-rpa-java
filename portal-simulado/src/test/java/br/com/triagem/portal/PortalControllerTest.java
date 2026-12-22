package br.com.triagem.portal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "portal.usuario=operador", "portal.senha=segredo", "portal.falhas-simuladas=0"})
@AutoConfigureMockMvc
class PortalControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("Fila exige autenticação")
    void filaExigeLogin() throws Exception {
        mvc.perform(get("/chamados")).andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Login válido leva à fila e login inválido é recusado")
    void login() throws Exception {
        mvc.perform(formLogin().user("operador").password("segredo"))
                .andExpect(authenticated())
                .andExpect(redirectedUrl("/chamados"));
        mvc.perform(formLogin().user("operador").password("errada")).andExpect(unauthenticated());
    }

    @Test
    @WithMockUser
    @DisplayName("Os 10 chamados são distribuídos em duas páginas")
    void filaPaginada() throws Exception {
        mvc.perform(get("/chamados"))
                .andExpect(model().attribute("totalPendentes", 10))
                .andExpect(model().attribute("chamados", hasSize(5)))
                .andExpect(content().string(containsString("data-testid=\"proxima-pagina\"")));
        mvc.perform(get("/chamados").param("pagina", "2"))
                .andExpect(model().attribute("chamados", hasSize(5)))
                .andExpect(content().string(containsString("CH-1010")));
    }

    @Test
    @WithMockUser
    @DisplayName("Detalhe exibe a descrição e chamado inexistente devolve 404")
    void detalhe() throws Exception {
        mvc.perform(get("/chamados/CH-1001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fora do ar em todas as filiais")));
        mvc.perform(get("/chamados/CH-9999")).andExpect(status().isNotFound());
    }
}
