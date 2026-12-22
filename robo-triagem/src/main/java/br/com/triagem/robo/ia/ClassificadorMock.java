package br.com.triagem.robo.ia;

import br.com.triagem.robo.dominio.Categoria;
import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import java.text.Normalizer;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Classificador local por palavras-chave. Dispensa chave de API e é determinístico,
 * o que o torna útil para demonstração, testes e como fallback do Gemini.
 */
public class ClassificadorMock implements ClassificadorIa {

    private static final Map<Categoria, List<String>> TERMOS_CATEGORIA = new EnumMap<>(Map.of(
            Categoria.SUPORTE_TECNICO, List.of("erro", "sistema", "senha", "vpn", "servidor", "impressora",
                    "computador", "fora do ar"),
            Categoria.FINANCEIRO, List.of("boleto", "nota fiscal", "notas fiscais", "pagamento", "reembolso",
                    "fatura ", "estorno", "cobranca"),
            Categoria.JURIDICO, List.of("processo judicial", "intimacao", "liminar", "clausula", "lgpd",
                    "advogado", "confidencialidade"),
            Categoria.RECLAMACAO, List.of("reclamacao", "insatisfeit", "descaso", "inaceitavel", "pessimo",
                    "cancelar", "atendimento")));

    private static final List<String> TERMOS_CRITICA =
            List.of("fora do ar", "parado", "liminar", "prazo de 24 horas", "vazamento");
    private static final List<String> TERMOS_ALTA =
            List.of("urgente", "vence hoje", "ainda hoje", "bloqueado", "cancelar");
    private static final List<String> TERMOS_BAIXA =
            List.of("duvida", "sem pressa", "nao tem pressa", "quando possivel");

    private static final int TAMANHO_RESUMO = 200;

    @Override
    public Classificacao classificar(ChamadoColetado chamado) {
        String texto = normalizar(chamado.titulo() + " " + chamado.descricao());
        Categoria categoria = definirCategoria(texto);
        Prioridade prioridade = definirPrioridade(texto);
        return new Classificacao(categoria, prioridade, resumir(chamado), sugerirAcao(categoria, prioridade));
    }

    @Override
    public OrigemClassificacao origem() {
        return OrigemClassificacao.MOCK;
    }

    private Categoria definirCategoria(String texto) {
        Categoria melhor = Categoria.OUTROS;
        long maiorPontuacao = 0;
        for (var entrada : TERMOS_CATEGORIA.entrySet()) {
            long pontuacao = entrada.getValue().stream().filter(texto::contains).count();
            if (pontuacao > maiorPontuacao) {
                maiorPontuacao = pontuacao;
                melhor = entrada.getKey();
            }
        }
        return melhor;
    }

    private Prioridade definirPrioridade(String texto) {
        if (contemAlgum(texto, TERMOS_CRITICA)) {
            return Prioridade.CRITICA;
        }
        if (contemAlgum(texto, TERMOS_ALTA)) {
            return Prioridade.ALTA;
        }
        return contemAlgum(texto, TERMOS_BAIXA) ? Prioridade.BAIXA : Prioridade.MEDIA;
    }

    private String resumir(ChamadoColetado chamado) {
        String descricao = chamado.descricao() == null ? "" : chamado.descricao().strip();
        // Ponto seguido de espaço, para não cortar em valores como "R$ 4.870,00"
        String primeiraFrase = descricao.split("(?<=[.!?])\\s", 2)[0];
        String resumo = chamado.titulo() + ". " + primeiraFrase;
        return resumo.length() <= TAMANHO_RESUMO ? resumo : resumo.substring(0, TAMANHO_RESUMO - 3) + "...";
    }

    private String sugerirAcao(Categoria categoria, Prioridade prioridade) {
        String acao = switch (categoria) {
            case SUPORTE_TECNICO -> "Encaminhar ao time de Suporte e verificar o serviço afetado";
            case FINANCEIRO -> "Encaminhar ao Financeiro para conferir valores e documentos";
            case JURIDICO -> "Encaminhar ao Jurídico para análise do documento e do prazo";
            case RECLAMACAO -> "Encaminhar ao Pós-venda e retornar o contato do cliente";
            case OUTROS -> "Encaminhar para triagem manual";
        };
        return switch (prioridade) {
            case CRITICA -> acao + ". Acionar o responsável imediatamente.";
            case ALTA -> acao + ". Tratar ainda hoje.";
            case MEDIA -> acao + ". Tratar em até 2 dias úteis.";
            case BAIXA -> acao + ". Atender conforme a ordem da fila.";
        };
    }

    private static boolean contemAlgum(String texto, List<String> termos) {
        return termos.stream().anyMatch(texto::contains);
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
