package br.com.triagem.robo.dominio;

/** Resposta estruturada do classificador. O construtor recusa respostas incompletas da IA. */
public record Classificacao(
        Categoria categoria,
        Prioridade prioridade,
        String resumoExecutivo,
        String acaoSugerida) {

    public Classificacao {
        if (categoria == null || prioridade == null) {
            throw new IllegalArgumentException("categoria e prioridade são obrigatórias");
        }
        if (resumoExecutivo == null || resumoExecutivo.isBlank() || acaoSugerida == null || acaoSugerida.isBlank()) {
            throw new IllegalArgumentException("resumoExecutivo e acaoSugerida são obrigatórios");
        }
    }
}
