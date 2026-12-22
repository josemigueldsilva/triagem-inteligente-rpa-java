package br.com.triagem.robo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** O robô roda uma vez e termina; o agendamento fica com cron, Kubernetes CronJob ou similar. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RoboTriagemApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(RoboTriagemApplication.class, args)));
    }
}
