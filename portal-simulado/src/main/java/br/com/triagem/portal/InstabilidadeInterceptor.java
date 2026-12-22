package br.com.triagem.portal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Responde 503 nos primeiros acessos aos chamados, para exercitar as retentativas do robô. */
@Component
public class InstabilidadeInterceptor implements HandlerInterceptor, WebMvcConfigurer {

    private final AtomicInteger falhasRestantes;

    public InstabilidadeInterceptor(PortalProperties propriedades) {
        this.falhasRestantes = new AtomicInteger(propriedades.falhasSimuladas());
    }

    @Override
    public boolean preHandle(HttpServletRequest requisicao, HttpServletResponse resposta, Object handler)
            throws Exception {
        if (falhasRestantes.getAndUpdate(restantes -> Math.max(0, restantes - 1)) > 0) {
            resposta.sendError(HttpStatus.SERVICE_UNAVAILABLE.value());
            return false;
        }
        return true;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(this).addPathPatterns("/chamados/**");
    }
}
