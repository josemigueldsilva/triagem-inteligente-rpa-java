package br.com.triagem.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PortalSimuladoApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortalSimuladoApplication.class, args);
    }
}
