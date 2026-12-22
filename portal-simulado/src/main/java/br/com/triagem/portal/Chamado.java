package br.com.triagem.portal;

import java.time.LocalDateTime;

public record Chamado(
        String numero,
        String titulo,
        String solicitante,
        String setor,
        LocalDateTime abertoEm,
        String descricao) {
}
