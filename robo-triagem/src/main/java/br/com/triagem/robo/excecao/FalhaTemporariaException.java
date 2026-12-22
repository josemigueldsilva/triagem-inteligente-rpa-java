package br.com.triagem.robo.excecao;

/** Falha que pode se resolver sozinha (rede, timeout, 429, 5xx). É a única que gera retentativa. */
public class FalhaTemporariaException extends RuntimeException {

    public FalhaTemporariaException(String mensagem) {
        super(mensagem);
    }

    public FalhaTemporariaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
