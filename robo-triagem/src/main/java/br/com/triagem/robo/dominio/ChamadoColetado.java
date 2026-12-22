package br.com.triagem.robo.dominio;

/** Conteúdo completo lido na tela de detalhe. */
public record ChamadoColetado(String numero, String titulo, String solicitante, String setor, String descricao) {
}
