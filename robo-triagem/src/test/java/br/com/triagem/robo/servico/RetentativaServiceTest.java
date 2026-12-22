package br.com.triagem.robo.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.excecao.FalhaPermanenteException;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.retry.backoff.Sleeper;

@ExtendWith(MockitoExtension.class)
class RetentativaServiceTest {

    /** O Sleeper é um mock: o teste confere o tempo de espera pedido sem esperar de verdade. */
    @Mock
    private Sleeper sleeper;
    @Mock
    private Supplier<String> operacao;

    private RetentativaService retentativa;

    @BeforeEach
    void preparar() {
        retentativa = new RetentativaService(Cenarios.propriedades(), sleeper);
    }

    @Test
    @DisplayName("Sucesso na primeira tentativa não gera espera")
    void sucessoImediato() throws Exception {
        when(operacao.get()).thenReturn("ok");

        assertThat(retentativa.executar("teste", operacao)).isEqualTo("ok");

        verify(operacao).get();
        verify(sleeper, never()).sleep(anyLong());
    }

    @Test
    @DisplayName("Falha temporária é repetida com espera de 1s e depois 2s")
    void backoffExponencial() throws Exception {
        when(operacao.get())
                .thenThrow(new FalhaTemporariaException("timeout"))
                .thenThrow(new FalhaTemporariaException("timeout"))
                .thenReturn("ok");

        assertThat(retentativa.executar("teste", operacao)).isEqualTo("ok");

        InOrder ordem = inOrder(sleeper);
        ordem.verify(sleeper).sleep(1000L);
        ordem.verify(sleeper).sleep(2000L);
        ordem.verifyNoMoreInteractions();
    }

    @Test
    @DisplayName("Relança a última falha quando as tentativas se esgotam")
    void tentativasEsgotadas() {
        when(operacao.get()).thenThrow(new FalhaTemporariaException("portal fora do ar"));

        assertThatThrownBy(() -> retentativa.executar("teste", operacao))
                .isInstanceOf(FalhaTemporariaException.class)
                .hasMessage("portal fora do ar");

        verify(operacao, times(3)).get();
    }

    @Test
    @DisplayName("Falha permanente não é repetida")
    void falhaPermanente() throws Exception {
        when(operacao.get()).thenThrow(new FalhaPermanenteException("chave inválida"));

        assertThatThrownBy(() -> retentativa.executar("teste", operacao))
                .isInstanceOf(FalhaPermanenteException.class);

        verify(operacao).get();
        verify(sleeper, never()).sleep(anyLong());
    }
}
