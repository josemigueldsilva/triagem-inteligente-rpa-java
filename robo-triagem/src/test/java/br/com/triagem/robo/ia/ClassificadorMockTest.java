package br.com.triagem.robo.ia;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.triagem.robo.dominio.Categoria;
import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.Prioridade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClassificadorMockTest {

    private final ClassificadorMock classificador = new ClassificadorMock();

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            ERP fora do ar          | O servidor está com erro.                   | SUPORTE_TECNICO | CRITICA
            Boleto vence hoje       | Pagamento ainda não liberado.               | FINANCEIRO      | ALTA
            Intimação recebida      | Há uma liminar no processo judicial.        | JURIDICO        | CRITICA
            Reclamação de cliente   | Atendimento péssimo.                        | RECLAMACAO      | MEDIA
            Dúvida sobre impressora | Pode ser quando possível.                   | SUPORTE_TECNICO | BAIXA
            Troca de crachá         | Preciso de um crachá novo.                  | OUTROS          | MEDIA
            """)
    @DisplayName("Classifica por palavras-chave, ignorando acentos e maiúsculas")
    void classifica(String titulo, String descricao, Categoria categoria, Prioridade prioridade) {
        Classificacao resultado = classificador.classificar(chamado(titulo, descricao));

        assertThat(resultado.categoria()).isEqualTo(categoria);
        assertThat(resultado.prioridade()).isEqualTo(prioridade);
    }

    @Test
    @DisplayName("Resumo usa a primeira frase sem cortar valores em reais")
    void resumo() {
        Classificacao resultado = classificador.classificar(
                chamado("Boleto", "Valor de R$ 4.870,00 em aberto. Segunda frase."));

        assertThat(resultado.resumoExecutivo()).isEqualTo("Boleto. Valor de R$ 4.870,00 em aberto.");
    }

    private ChamadoColetado chamado(String titulo, String descricao) {
        return new ChamadoColetado("CH-1", titulo, "Ana", "Vendas", descricao);
    }
}
