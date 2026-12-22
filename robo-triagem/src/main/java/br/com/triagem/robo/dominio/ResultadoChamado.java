package br.com.triagem.robo.dominio;

/** Desfecho de um chamado dentro de uma execução; é a matéria-prima do relatório. */
public record ResultadoChamado(
        String numero,
        String titulo,
        Situacao situacao,
        Classificacao classificacao,
        String observacao) {

    public enum Situacao { SUCESSO, FALHA, IGNORADO }

    public static ResultadoChamado sucesso(ResumoChamado chamado, ResultadoClassificacao resultado) {
        return new ResultadoChamado(chamado.numero(), chamado.titulo(), Situacao.SUCESSO,
                resultado.classificacao(), "Origem: " + resultado.origem());
    }

    public static ResultadoChamado falha(ResumoChamado chamado, String erro) {
        return new ResultadoChamado(chamado.numero(), chamado.titulo(), Situacao.FALHA, null, erro);
    }

    public static ResultadoChamado ignorado(ResumoChamado chamado, DecisaoProcessamento motivo) {
        return new ResultadoChamado(chamado.numero(), chamado.titulo(), Situacao.IGNORADO, null, motivo.name());
    }
}
