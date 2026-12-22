package br.com.triagem.robo.dominio;

public enum StatusExecucao {
    EM_ANDAMENTO,
    CONCLUIDA,
    CONCLUIDA_COM_FALHAS,
    /** A fila não pôde ser lida ou o processamento foi interrompido no meio. */
    ABORTADA
}
