package br.com.triagem.robo.dominio;

/** Linha da fila: o mínimo para decidir se vale a pena abrir o chamado. */
public record ResumoChamado(String numero, String titulo) {
}
