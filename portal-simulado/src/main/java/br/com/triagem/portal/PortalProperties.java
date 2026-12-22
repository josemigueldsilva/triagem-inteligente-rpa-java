package br.com.triagem.portal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("portal")
public record PortalProperties(
        String usuario,
        String senha,
        int itensPorPagina,
        int atrasoRenderizacaoMs,
        int falhasSimuladas) {
}
