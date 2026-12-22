package br.com.triagem.portal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class InstabilidadeInterceptorTest {

    @Test
    @DisplayName("Falha somente a quantidade configurada de acessos")
    void falhaQuantidadeConfigurada() throws Exception {
        var interceptor = new InstabilidadeInterceptor(new PortalProperties("u", "s", 5, 0, 2));

        assertThat(acessar(interceptor)).isEqualTo(503);
        assertThat(acessar(interceptor)).isEqualTo(503);
        assertThat(acessar(interceptor)).isEqualTo(200);
        assertThat(acessar(interceptor)).isEqualTo(200);
    }

    private int acessar(InstabilidadeInterceptor interceptor) throws Exception {
        var resposta = new MockHttpServletResponse();
        interceptor.preHandle(new MockHttpServletRequest(), resposta, new Object());
        return resposta.getStatus();
    }
}
