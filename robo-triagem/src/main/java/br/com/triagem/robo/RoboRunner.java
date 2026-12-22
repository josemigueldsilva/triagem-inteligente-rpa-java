package br.com.triagem.robo;

import br.com.triagem.robo.dominio.StatusExecucao;
import br.com.triagem.robo.servico.OrquestradorTriagemService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;

/** Dispara a triagem e traduz o desfecho em código de saída, para o agendador saber se deu certo. */
@Component
public class RoboRunner implements CommandLineRunner, ExitCodeGenerator {

    private final OrquestradorTriagemService orquestrador;
    private StatusExecucao status = StatusExecucao.ABORTADA;

    public RoboRunner(OrquestradorTriagemService orquestrador) {
        this.orquestrador = orquestrador;
    }

    @Override
    public void run(String... args) {
        status = orquestrador.executar().status();
    }

    @Override
    public int getExitCode() {
        return switch (status) {
            case CONCLUIDA -> 0;
            case CONCLUIDA_COM_FALHAS -> 2;
            default -> 1;
        };
    }
}
