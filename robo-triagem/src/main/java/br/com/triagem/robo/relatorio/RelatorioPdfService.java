package br.com.triagem.robo.relatorio;

import br.com.triagem.robo.config.RoboProperties;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResultadoChamado;
import br.com.triagem.robo.dominio.ResumoExecucao;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Gera o PDF consolidado da execução: totais, distribuições e a lista de chamados. */
@Service
public class RelatorioPdfService {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final Color AZUL = new Color(18, 57, 79);
    private static final Color CINZA = new Color(238, 241, 244);
    private static final Color VERMELHO = new Color(163, 28, 28);

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, AZUL);
    private static final Font SECAO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, AZUL);
    private static final Font CABECALHO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 9);
    private static final Font DESTAQUE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, VERMELHO);
    private static final Font NUMERO_GRANDE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, AZUL);

    private final Path diretorio;
    private final Clock relogio;

    public RelatorioPdfService(RoboProperties propriedades, Clock relogio) {
        this.diretorio = propriedades.relatorio().diretorio();
        this.relogio = relogio;
    }

    public Path gerar(ResumoExecucao resumo) {
        Path arquivo = diretorio.resolve("relatorio-execucao-%d_%s.pdf".formatted(
                resumo.execucaoId(), CARIMBO.format(resumo.finalizadaEm().atZone(relogio.getZone()))));
        try {
            Files.createDirectories(diretorio);
            try (OutputStream saida = Files.newOutputStream(arquivo);
                    Document documento = new Document(PageSize.A4.rotate(), 36, 36, 36, 36)) {
                PdfWriter.getInstance(documento, saida);
                documento.addTitle("Relatório de triagem - execução " + resumo.execucaoId());
                documento.open();
                escrever(documento, resumo);
            }
            return arquivo;
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gravar o relatório", e);
        } catch (DocumentException e) {
            throw new IllegalStateException("Não foi possível montar o relatório", e);
        }
    }

    private void escrever(Document documento, ResumoExecucao resumo) {
        documento.add(new Paragraph("Relatório de triagem de chamados", TITULO));
        documento.add(new Paragraph("Execução %d | %s | Início: %s | Fim: %s | Duração: %d s".formatted(
                resumo.execucaoId(), resumo.status(), formatar(resumo.iniciadaEm()), formatar(resumo.finalizadaEm()),
                Duration.between(resumo.iniciadaEm(), resumo.finalizadaEm()).toSeconds()), NORMAL));
        if (resumo.erroFatal() != null) {
            documento.add(new Paragraph("Execução interrompida: " + resumo.erroFatal(), DESTAQUE));
        }

        documento.add(totais(resumo));
        documento.add(distribuicoes(resumo));

        if (!resumo.resultados().isEmpty()) {
            documento.add(secao("Chamados"));
            documento.add(chamados(resumo));
        }
    }

    private PdfPTable totais(ResumoExecucao resumo) {
        PdfPTable tabela = tabela(4, 14);
        tabela.addCell(indicador("Lidos", resumo.totalLido()));
        tabela.addCell(indicador("Sucesso", resumo.totalSucesso()));
        tabela.addCell(indicador("Falha", resumo.totalFalha()));
        tabela.addCell(indicador("Ignorados (já tratados)", resumo.totalIgnorado()));
        return tabela;
    }

    private PdfPTable distribuicoes(ResumoExecucao resumo) {
        PdfPTable lado = tabela(2, 6);
        lado.addCell(blocoDistribuicao("Por categoria", resumo.porCategoria(), resumo.totalSucesso()));
        lado.addCell(blocoDistribuicao("Por prioridade", resumo.porPrioridade(), resumo.totalSucesso()));
        return lado;
    }

    private PdfPCell blocoDistribuicao(String titulo, Map<? extends Enum<?>, Long> contagem, int total) {
        PdfPTable tabela = tabela(new float[] {3, 1, 1}, 4);
        adicionarCabecalho(tabela, "Valor", "Qtd.", "%");
        contagem.forEach((valor, quantidade) -> {
            tabela.addCell(celula(valor.name(), NORMAL));
            tabela.addCell(celula(String.valueOf(quantidade), NORMAL));
            tabela.addCell(celula(total == 0 ? "-" : Math.round(100.0 * quantidade / total) + "%", NORMAL));
        });

        PdfPCell bloco = new PdfPCell();
        bloco.setBorder(PdfPCell.NO_BORDER);
        bloco.setPaddingRight(8);
        bloco.addElement(secao(titulo));
        bloco.addElement(tabela);
        return bloco;
    }

    private PdfPTable chamados(ResumoExecucao resumo) {
        PdfPTable tabela = tabela(new float[] {1.1f, 1.2f, 2f, 1.2f, 4.5f, 4f}, 4);
        adicionarCabecalho(tabela, "Número", "Situação", "Categoria", "Prioridade", "Resumo", "Ação / observação");
        tabela.setHeaderRows(1);
        for (ResultadoChamado chamado : resumo.resultados()) {
            Classificacao classificacao = chamado.classificacao();
            boolean falhou = chamado.situacao() == ResultadoChamado.Situacao.FALHA;
            tabela.addCell(celula(chamado.numero(), NORMAL));
            tabela.addCell(celula(chamado.situacao().name(), falhou ? DESTAQUE : NORMAL));
            if (classificacao == null) {
                tabela.addCell(celula("-", NORMAL));
                tabela.addCell(celula("-", NORMAL));
                tabela.addCell(celula(chamado.titulo(), NORMAL));
                tabela.addCell(celula(chamado.observacao(), NORMAL));
            } else {
                boolean critico = classificacao.prioridade() == Prioridade.CRITICA;
                tabela.addCell(celula(classificacao.categoria().name(), NORMAL));
                tabela.addCell(celula(classificacao.prioridade().name(), critico ? DESTAQUE : NORMAL));
                tabela.addCell(celula(classificacao.resumoExecutivo(), NORMAL));
                tabela.addCell(celula(classificacao.acaoSugerida(), NORMAL));
            }
        }
        return tabela;
    }

    private String formatar(Instant instante) {
        return DATA_HORA.format(instante.atZone(relogio.getZone()));
    }

    private static Paragraph secao(String texto) {
        Paragraph paragrafo = new Paragraph(texto, SECAO);
        paragrafo.setSpacingBefore(8);
        return paragrafo;
    }

    private static PdfPTable tabela(int colunas, float espacoAntes) {
        return configurar(new PdfPTable(colunas), espacoAntes);
    }

    private static PdfPTable tabela(float[] larguras, float espacoAntes) {
        return configurar(new PdfPTable(larguras), espacoAntes);
    }

    private static PdfPTable configurar(PdfPTable tabela, float espacoAntes) {
        tabela.setWidthPercentage(100);
        tabela.setSpacingBefore(espacoAntes);
        return tabela;
    }

    private static void adicionarCabecalho(PdfPTable tabela, String... titulos) {
        for (String titulo : titulos) {
            PdfPCell celula = celula(titulo, CABECALHO);
            celula.setBackgroundColor(AZUL);
            tabela.addCell(celula);
        }
    }

    private static PdfPCell indicador(String rotulo, int valor) {
        PdfPCell celula = new PdfPCell();
        celula.setBackgroundColor(CINZA);
        celula.setBorderColor(Color.WHITE);
        celula.setBorderWidth(3);
        celula.setPadding(8);
        Paragraph numero = new Paragraph(String.valueOf(valor), NUMERO_GRANDE);
        numero.setAlignment(Element.ALIGN_CENTER);
        Paragraph legenda = new Paragraph(rotulo, NORMAL);
        legenda.setAlignment(Element.ALIGN_CENTER);
        celula.addElement(numero);
        celula.addElement(legenda);
        return celula;
    }

    private static PdfPCell celula(String texto, Font fonte) {
        PdfPCell celula = new PdfPCell(new Phrase(texto, fonte));
        celula.setPadding(4);
        celula.setBorderColor(new Color(213, 220, 226));
        return celula;
    }
}
