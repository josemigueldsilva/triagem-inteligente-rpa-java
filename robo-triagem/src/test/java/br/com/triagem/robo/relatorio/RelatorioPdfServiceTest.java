package br.com.triagem.robo.relatorio;

import static br.com.triagem.robo.Cenarios.AGORA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.dominio.Categoria;
import br.com.triagem.robo.dominio.DecisaoProcessamento;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResultadoChamado;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.dominio.ResumoExecucao;
import br.com.triagem.robo.dominio.StatusExecucao;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RelatorioPdfServiceTest {

    @TempDir
    private Path diretorio;

    private final ResumoExecucao resumo = ResumoExecucao.consolidar(7L, AGORA, AGORA.plusSeconds(42), 3, List.of(
            ResultadoChamado.sucesso(new ResumoChamado("CH-1", "ERP"), new ResultadoClassificacao(
                    Cenarios.classificacao(Prioridade.CRITICA), OrigemClassificacao.MOCK)),
            ResultadoChamado.falha(new ResumoChamado("CH-2", "Boleto"), "timeout"),
            ResultadoChamado.ignorado(new ResumoChamado("CH-3", "Contrato"), DecisaoProcessamento.JA_CONCLUIDO)),
            null);

    @Test
    @DisplayName("Consolida totais e distribuições só com os chamados classificados")
    void consolidacao() {
        assertThat(resumo.status()).isEqualTo(StatusExecucao.CONCLUIDA_COM_FALHAS);
        assertThat(resumo.totalLido()).isEqualTo(3);
        assertThat(resumo.totalSucesso()).isEqualTo(1);
        assertThat(resumo.totalFalha()).isEqualTo(1);
        assertThat(resumo.totalIgnorado()).isEqualTo(1);
        assertThat(resumo.porCategoria())
                .containsEntry(Categoria.SUPORTE_TECNICO, 1L)
                .containsEntry(Categoria.FINANCEIRO, 0L);
        assertThat(resumo.porPrioridade()).containsEntry(Prioridade.CRITICA, 1L);
    }

    @Test
    @DisplayName("O PDF gerado contém os chamados e os totais")
    void conteudoDoPdf() throws Exception {
        Path arquivo = new RelatorioPdfService(Cenarios.propriedades(diretorio), Cenarios.RELOGIO).gerar(resumo);

        PdfReader leitor = new PdfReader(Files.readAllBytes(arquivo));
        String texto = new PdfTextExtractor(leitor).getTextFromPage(1);
        leitor.close();
        assertThat(texto).contains("CH-1", "CH-2", "CH-3", "CRITICA", "timeout", "JA_CONCLUIDO");
    }
}
