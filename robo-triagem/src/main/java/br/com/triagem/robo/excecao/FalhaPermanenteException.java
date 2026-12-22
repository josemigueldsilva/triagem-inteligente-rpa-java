package br.com.triagem.robo.excecao;

/** Falha que repetir não resolve (credencial inválida, requisição recusada). Encerra na primeira tentativa. */
public class FalhaPermanenteException extends RuntimeException {

    public FalhaPermanenteException(String mensagem) {
        super(mensagem);
    }

    public FalhaPermanenteException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
