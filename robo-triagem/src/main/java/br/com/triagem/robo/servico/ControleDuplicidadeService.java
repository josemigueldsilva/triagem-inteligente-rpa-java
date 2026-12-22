package br.com.triagem.robo.servico;

import br.com.triagem.robo.config.RoboProperties;
import br.com.triagem.robo.dominio.DecisaoProcessamento;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.dominio.StatusChamado;
import br.com.triagem.robo.persistencia.Chamado;
import br.com.triagem.robo.persistencia.ChamadoRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Garante que cada chamado seja processado uma única vez.
 *
 * <p>Não é {@code @Transactional} de propósito: a violação da chave única precisa encerrar só a transação do
 * INSERT, sem contaminar a decisão tomada em seguida.
 */
@Service
public class ControleDuplicidadeService {

    private final ChamadoRepository repositorio;
    private final Clock relogio;
    private final Duration expiracaoProcessamento;

    public ControleDuplicidadeService(ChamadoRepository repositorio, Clock relogio, RoboProperties propriedades) {
        this.repositorio = repositorio;
        this.relogio = relogio;
        this.expiracaoProcessamento = propriedades.duplicidade().expiracaoProcessamento();
    }

    public DecisaoProcessamento reservar(ResumoChamado chamado, Long execucaoId) {
        Instant agora = relogio.instant();
        Optional<Chamado> existente = repositorio.findByNumero(chamado.numero());

        if (existente.isEmpty()) {
            return registrarNovo(chamado, execucaoId, agora);
        }
        if (existente.get().getStatus() == StatusChamado.CONCLUIDO) {
            return DecisaoProcessamento.JA_CONCLUIDO;
        }
        int reservados = repositorio.reservarParaReprocessamento(
                chamado.numero(), execucaoId, agora, agora.minus(expiracaoProcessamento));
        return reservados == 1
                ? DecisaoProcessamento.PROCESSAR
                : DecisaoProcessamento.EM_PROCESSAMENTO_POR_OUTRO;
    }

    private DecisaoProcessamento registrarNovo(ResumoChamado chamado, Long execucaoId, Instant agora) {
        try {
            repositorio.saveAndFlush(new Chamado(chamado, execucaoId, agora));
            return DecisaoProcessamento.PROCESSAR;
        } catch (DataIntegrityViolationException e) {
            // Outro robô inseriu o mesmo número entre a consulta e o INSERT; se foi outra causa, o erro segue.
            if (repositorio.findByNumero(chamado.numero()).isEmpty()) {
                throw e;
            }
            return DecisaoProcessamento.EM_PROCESSAMENTO_POR_OUTRO;
        }
    }
}
