package br.com.triagem.robo.servico;

import static br.com.triagem.robo.Cenarios.COLETADO;
import static br.com.triagem.robo.Cenarios.EXECUCAO_ID;
import static br.com.triagem.robo.Cenarios.RESUMO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.coleta.PortalChamados;
import br.com.triagem.robo.dominio.DecisaoProcessamento;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResultadoChamado;
import br.com.triagem.robo.dominio.ResultadoChamado.Situacao;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.retry.backoff.Sleeper;

@ExtendWith(MockitoExtension.class)
class ProcessadorChamadoServiceTest {

    private static final ResultadoClassificacao RESULTADO =
            new ResultadoClassificacao(Cenarios.classificacao(Prioridade.CRITICA), OrigemClassificacao.MOCK);

    @Mock
    private PortalChamados portal;
    @Mock
    private ControleDuplicidadeService duplicidade;
    @Mock
    private ClassificacaoService classificacao;
    @Mock
    private RegistroChamadoService registro;
    @Mock
    private AlertaService alertas;

    private ProcessadorChamadoService processador;

    @BeforeEach
    void preparar() {
        processador = new ProcessadorChamadoService(portal, duplicidade, classificacao, registro, alertas,
                new RetentativaService(Cenarios.propriedades(), mock(Sleeper.class)));
    }

    @Test
    @DisplayName("Fluxo feliz: coleta, classifica, grava e avalia o alerta")
    void sucesso() {
        when(duplicidade.reservar(RESUMO, EXECUCAO_ID)).thenReturn(DecisaoProcessamento.PROCESSAR);
        when(portal.lerDetalhe("CH-1")).thenReturn(COLETADO);
        when(classificacao.classificar(COLETADO)).thenReturn(RESULTADO);

        ResultadoChamado resultado = processador.processar(RESUMO, EXECUCAO_ID);

        assertThat(resultado.situacao()).isEqualTo(Situacao.SUCESSO);
        verify(registro).concluir(COLETADO, RESULTADO);
        verify(alertas).avaliarClassificacao(EXECUCAO_ID, "CH-1", RESULTADO.classificacao());
    }

    @Test
    @DisplayName("Chamado já concluído não abre o navegador nem consome IA")
    void duplicado() {
        when(duplicidade.reservar(RESUMO, EXECUCAO_ID)).thenReturn(DecisaoProcessamento.JA_CONCLUIDO);

        ResultadoChamado resultado = processador.processar(RESUMO, EXECUCAO_ID);

        assertThat(resultado.situacao()).isEqualTo(Situacao.IGNORADO);
        verifyNoInteractions(portal, classificacao, registro, alertas);
    }

    @Test
    @DisplayName("Falha persistente na navegação é gravada e alertada após 3 tentativas")
    void falhaNaColeta() {
        when(duplicidade.reservar(RESUMO, EXECUCAO_ID)).thenReturn(DecisaoProcessamento.PROCESSAR);
        when(portal.lerDetalhe("CH-1")).thenThrow(new FalhaTemporariaException("timeout na página"));

        ResultadoChamado resultado = processador.processar(RESUMO, EXECUCAO_ID);

        assertThat(resultado.situacao()).isEqualTo(Situacao.FALHA);
        verify(portal, times(3)).lerDetalhe("CH-1");
        verify(registro).registrarFalha("CH-1", "timeout na página");
        verify(alertas).alertarFalhaChamado(eq(EXECUCAO_ID), eq("CH-1"), contains("timeout"));
        verify(registro, never()).concluir(any(), any());
    }

    @Test
    @DisplayName("Falha na classificação não marca o chamado como concluído")
    void falhaNaClassificacao() {
        when(duplicidade.reservar(RESUMO, EXECUCAO_ID)).thenReturn(DecisaoProcessamento.PROCESSAR);
        when(portal.lerDetalhe("CH-1")).thenReturn(COLETADO);
        when(classificacao.classificar(COLETADO)).thenThrow(new FalhaTemporariaException("HTTP 503"));

        assertThat(processador.processar(RESUMO, EXECUCAO_ID).situacao()).isEqualTo(Situacao.FALHA);

        verify(registro).registrarFalha("CH-1", "HTTP 503");
        verify(registro, never()).concluir(any(), any());
    }
}
