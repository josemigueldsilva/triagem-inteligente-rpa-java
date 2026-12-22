package br.com.triagem.robo.excecao;

/** Resume exceções em uma linha: as do Selenium trazem versão, sistema e capabilities junto da mensagem. */
public final class MensagemErro {

    private static final int TAMANHO_MAXIMO = 500;

    private MensagemErro() {
    }

    public static String resumir(Throwable erro) {
        String mensagem = erro.getMessage();
        if (mensagem == null || mensagem.isBlank()) {
            return erro.getClass().getSimpleName();
        }
        String primeiraLinha = mensagem.strip().lines().findFirst().orElse("").strip();
        return primeiraLinha.length() <= TAMANHO_MAXIMO
                ? primeiraLinha
                : primeiraLinha.substring(0, TAMANHO_MAXIMO);
    }
}
