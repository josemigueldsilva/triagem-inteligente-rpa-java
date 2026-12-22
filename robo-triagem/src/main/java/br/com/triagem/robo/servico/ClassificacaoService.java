package br.com.triagem.robo.servico;

import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.excecao.FalhaPermanenteException;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import br.com.triagem.robo.excecao.MensagemErro;
import br.com.triagem.robo.ia.ClassificadorIa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Classifica com o provedor principal, com retentativas e, se configurado, fallback local. */
public class ClassificacaoService {

    private static final Logger log = LoggerFactory.getLogger(ClassificacaoService.class);

    private final ClassificadorIa principal;
    private final ClassificadorIa fallback;
    private final RetentativaService retentativa;

    /** @param fallback classificador reserva, ou nulo para deixar a falha chegar a quem chamou */
    public ClassificacaoService(ClassificadorIa principal, ClassificadorIa fallback, RetentativaService retentativa) {
        this.principal = principal;
        this.fallback = fallback;
        this.retentativa = retentativa;
    }

    public ResultadoClassificacao classificar(ChamadoColetado chamado) {
        try {
            return new ResultadoClassificacao(
                    retentativa.executar("classificação por IA", () -> principal.classificar(chamado)),
                    principal.origem());
        } catch (FalhaTemporariaException | FalhaPermanenteException e) {
            if (fallback == null) {
                throw e;
            }
            log.atWarn().addKeyValue("erro", MensagemErro.resumir(e))
                    .log("IA indisponível; usando o classificador local");
            return new ResultadoClassificacao(fallback.classificar(chamado), OrigemClassificacao.MOCK_FALLBACK);
        }
    }
}
