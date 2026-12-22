package br.com.triagem.robo.servico;

import static br.com.triagem.robo.Cenarios.COLETADO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.excecao.FalhaPermanenteException;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import br.com.triagem.robo.ia.ClassificadorIa;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.retry.backoff.Sleeper;

@ExtendWith(MockitoExtension.class)
class ClassificacaoServiceTest {

    private static final Classificacao RESPOSTA = Cenarios.classificacao(Prioridade.ALTA);

    @Mock
    private ClassificadorIa gemini;
    @Mock
    private ClassificadorIa local;

    private final RetentativaService retentativa =
            new RetentativaService(Cenarios.propriedades(), mock(Sleeper.class));

    @Test
    @DisplayName("Usa o provedor principal e registra a origem")
    void provedorPrincipal() {
        when(gemini.classificar(COLETADO)).thenReturn(RESPOSTA);
        when(gemini.origem()).thenReturn(OrigemClassificacao.GEMINI);

        var resultado = new ClassificacaoService(gemini, local, retentativa).classificar(COLETADO);

        assertThat(resultado.classificacao()).isEqualTo(RESPOSTA);
        assertThat(resultado.origem()).isEqualTo(OrigemClassificacao.GEMINI);
        verifyNoInteractions(local);
    }

    @Test
    @DisplayName("Recupera-se de uma falha temporária da API sem acionar o fallback")
    void recuperaNaSegundaTentativa() {
        when(gemini.classificar(COLETADO))
                .thenThrow(new FalhaTemporariaException("HTTP 503"))
                .thenReturn(RESPOSTA);
        when(gemini.origem()).thenReturn(OrigemClassificacao.GEMINI);

        var resultado = new ClassificacaoService(gemini, local, retentativa).classificar(COLETADO);

        assertThat(resultado.origem()).isEqualTo(OrigemClassificacao.GEMINI);
        verify(gemini, times(2)).classificar(COLETADO);
        verifyNoInteractions(local);
    }

    @Test
    @DisplayName("Esgotadas as tentativas, o fallback assume e fica identificado")
    void acionaFallback() {
        when(gemini.classificar(COLETADO)).thenThrow(new FalhaTemporariaException("HTTP 429"));
        when(local.classificar(COLETADO)).thenReturn(RESPOSTA);

        var resultado = new ClassificacaoService(gemini, local, retentativa).classificar(COLETADO);

        assertThat(resultado.origem()).isEqualTo(OrigemClassificacao.MOCK_FALLBACK);
        verify(gemini, times(3)).classificar(COLETADO);
    }

    @Test
    @DisplayName("Sem fallback, a falha chega a quem chamou")
    void semFallback() {
        when(gemini.classificar(COLETADO)).thenThrow(new FalhaPermanenteException("HTTP 400"));

        var servico = new ClassificacaoService(gemini, null, retentativa);

        assertThatThrownBy(() -> servico.classificar(COLETADO)).isInstanceOf(FalhaPermanenteException.class);
        verify(gemini).classificar(COLETADO);
    }
}
