package br.com.triagem.robo.log;

import org.slf4j.MDC;

/**
 * Coloca chamado e etapa no MDC, para que todo log do bloco saia com esses campos.
 * Ao fechar, restaura o valor anterior, o que permite aninhar contextos.
 */
public final class ContextoLog implements AutoCloseable {

    public static final String ID_CHAMADO = "idChamado";
    public static final String ETAPA = "etapa";

    private final String campo;
    private final String valorAnterior;

    private ContextoLog(String campo, String valor) {
        this.campo = campo;
        this.valorAnterior = MDC.get(campo);
        MDC.put(campo, valor);
    }

    public static ContextoLog chamado(String numero) {
        return new ContextoLog(ID_CHAMADO, numero);
    }

    public static ContextoLog etapa(Etapa etapa) {
        return new ContextoLog(ETAPA, etapa.name());
    }

    @Override
    public void close() {
        if (valorAnterior == null) {
            MDC.remove(campo);
        } else {
            MDC.put(campo, valorAnterior);
        }
    }
}
