package br.com.triagem.robo;

import br.com.triagem.robo.config.RoboProperties;
import br.com.triagem.robo.dominio.Categoria;
import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResumoChamado;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

/** Dados de teste compartilhados. */
public final class Cenarios {

    public static final Instant AGORA = Instant.parse("2026-03-02T12:00:00Z");
    public static final Clock RELOGIO = Clock.fixed(AGORA, ZoneOffset.UTC);
    public static final long EXECUCAO_ID = 7L;
    public static final ResumoChamado RESUMO = new ResumoChamado("CH-1", "ERP fora do ar");
    public static final ChamadoColetado COLETADO =
            new ChamadoColetado("CH-1", "ERP fora do ar", "Marina", "Operações", "O sistema parou.");

    private Cenarios() {
    }

    public static Classificacao classificacao(Prioridade prioridade) {
        return new Classificacao(Categoria.SUPORTE_TECNICO, prioridade, "ERP indisponível.", "Acionar o Suporte.");
    }

    public static RoboProperties propriedades(Path diretorio) {
        return new RoboProperties(
                new RoboProperties.Portal("http://portal", "robo", "senha"),
                new RoboProperties.Selenium(true, Duration.ofSeconds(1), "", "", List.of(), diretorio),
                new RoboProperties.Retentativa(3, Duration.ofSeconds(1), 2, Duration.ofSeconds(15)),
                new RoboProperties.Duplicidade(Duration.ofMinutes(10)),
                new RoboProperties.Ia(RoboProperties.ModoIa.MOCK, false,
                        new RoboProperties.Gemini("http://gemini", "modelo", "", Duration.ofSeconds(1))),
                new RoboProperties.Alerta("", Duration.ofSeconds(1)),
                new RoboProperties.Relatorio(diretorio));
    }

    public static RoboProperties propriedades() {
        return propriedades(Path.of("target", "saida-testes"));
    }
}
