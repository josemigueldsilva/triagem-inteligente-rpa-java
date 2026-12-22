package br.com.triagem.robo.dominio;

import br.com.triagem.robo.dominio.ResultadoChamado.Situacao;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Números consolidados de uma execução, calculados a partir dos resultados individuais. */
public record ResumoExecucao(
        Long execucaoId,
        StatusExecucao status,
        Instant iniciadaEm,
        Instant finalizadaEm,
        int totalLido,
        int totalSucesso,
        int totalFalha,
        int totalIgnorado,
        Map<Categoria, Long> porCategoria,
        Map<Prioridade, Long> porPrioridade,
        List<ResultadoChamado> resultados,
        String erroFatal) {

    /**
     * @param totalLido  tamanho da fila lida; pode ser maior que os resultados se a execução foi interrompida
     * @param erroFatal  motivo da interrupção, ou nulo se a fila foi percorrida até o fim
     */
    public static ResumoExecucao consolidar(Long execucaoId, Instant iniciadaEm, Instant finalizadaEm,
            int totalLido, List<ResultadoChamado> resultados, String erroFatal) {
        int falhas = contar(resultados, Situacao.FALHA);
        return new ResumoExecucao(execucaoId, definirStatus(falhas, erroFatal), iniciadaEm, finalizadaEm,
                totalLido,
                contar(resultados, Situacao.SUCESSO),
                falhas,
                contar(resultados, Situacao.IGNORADO),
                distribuir(resultados, Categoria.class, Classificacao::categoria),
                distribuir(resultados, Prioridade.class, Classificacao::prioridade),
                List.copyOf(resultados),
                erroFatal);
    }

    private static StatusExecucao definirStatus(int falhas, String erroFatal) {
        if (erroFatal != null) {
            return StatusExecucao.ABORTADA;
        }
        return falhas > 0 ? StatusExecucao.CONCLUIDA_COM_FALHAS : StatusExecucao.CONCLUIDA;
    }

    private static int contar(List<ResultadoChamado> resultados, Situacao situacao) {
        return (int) resultados.stream().filter(resultado -> resultado.situacao() == situacao).count();
    }

    private static <E extends Enum<E>> Map<E, Long> distribuir(List<ResultadoChamado> resultados, Class<E> tipo,
            Function<Classificacao, E> campo) {
        Map<E, Long> contagem = new EnumMap<>(tipo);
        for (E valor : tipo.getEnumConstants()) {
            contagem.put(valor, 0L);
        }
        resultados.stream()
                .filter(resultado -> resultado.situacao() == Situacao.SUCESSO)
                .forEach(resultado -> contagem.merge(campo.apply(resultado.classificacao()), 1L, Long::sum));
        return contagem;
    }
}
