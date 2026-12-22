package br.com.triagem.robo.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.coleta.PortalChamados;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResultadoChamado;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.dominio.ResumoExecucao;
import br.com.triagem.robo.dominio.StatusExecucao;
import br.com.triagem.robo.excecao.FalhaPermanenteException;
import br.com.triagem.robo.persistencia.Execucao;
import br.com.triagem.robo.persistencia.ExecucaoRepository;
import br.com.triagem.robo.relatorio.RelatorioPdfService;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.retry.backoff.Sleeper;

@ExtendWith(MockitoExtension.class)
class OrquestradorTriagemServiceTest {

    private static final ResumoChamado A = new ResumoChamado("CH-1", "A");
    private static final ResumoChamado B = new ResumoChamado("CH-2", "B");
    private static final ResultadoClassificacao CLASSIFICADO =
            new ResultadoClassificacao(Cenarios.classificacao(Prioridade.ALTA), OrigemClassificacao.MOCK);

    @Mock
    private PortalChamados portal;
    @Mock
    private ProcessadorChamadoService processador;
    @Mock
    private AlertaService alertas;
    @Mock
    private RelatorioPdfService relatorio;
    @Mock
    private ExecucaoRepository execucoes;

    private OrquestradorTriagemService orquestrador;

    @BeforeEach
    void preparar() {
        when(execucoes.save(any(Execucao.class))).then(returnsFirstArg());
        orquestrador = new OrquestradorTriagemService(portal, processador,
                new RetentativaService(Cenarios.propriedades(), mock(Sleeper.class)),
                alertas, relatorio, execucoes, Cenarios.RELOGIO);
    }

    @Test
    @DisplayName("A falha de um chamado não impede os demais e aparece no status final")
    void falhaIsolada() {
        when(portal.listarPendentes()).thenReturn(List.of(A, B));
        when(processador.processar(eq(A), any())).thenReturn(ResultadoChamado.falha(A, "timeout"));
        when(processador.processar(eq(B), any())).thenReturn(ResultadoChamado.sucesso(B, CLASSIFICADO));
        when(relatorio.gerar(any())).thenReturn(Path.of("relatorio.pdf"));

        ResumoExecucao resumo = orquestrador.executar();

        assertThat(resumo.status()).isEqualTo(StatusExecucao.CONCLUIDA_COM_FALHAS);
        assertThat(resumo.totalLido()).isEqualTo(2);
        assertThat(resumo.totalSucesso()).isEqualTo(1);
        assertThat(resumo.totalFalha()).isEqualTo(1);
        verify(portal).encerrar();
    }

    @Test
    @DisplayName("Sem acesso à fila, a execução é abortada, alertada e ainda gera relatório")
    void filaInacessivel() {
        when(portal.listarPendentes()).thenThrow(new FalhaPermanenteException("senha recusada"));
        when(relatorio.gerar(any())).thenReturn(Path.of("relatorio.pdf"));

        ResumoExecucao resumo = orquestrador.executar();

        assertThat(resumo.status()).isEqualTo(StatusExecucao.ABORTADA);
        verify(alertas).alertarFalhaExecucao(any(), contains("senha recusada"));
        verify(relatorio).gerar(resumo);
        verify(portal).encerrar();
        verifyNoInteractions(processador);
    }

    @Test
    @DisplayName("Erro ao gerar o relatório não invalida a triagem")
    void relatorioComErro() {
        when(portal.listarPendentes()).thenReturn(List.of(A));
        when(processador.processar(eq(A), any())).thenReturn(ResultadoChamado.sucesso(A, CLASSIFICADO));
        when(relatorio.gerar(any())).thenThrow(new IllegalStateException("disco cheio"));

        assertThat(orquestrador.executar().status()).isEqualTo(StatusExecucao.CONCLUIDA);
    }
}
