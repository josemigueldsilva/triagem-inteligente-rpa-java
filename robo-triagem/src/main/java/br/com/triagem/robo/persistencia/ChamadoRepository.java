package br.com.triagem.robo.persistencia;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    Optional<Chamado> findByNumero(String numero);

    /**
     * Reserva o chamado de forma atômica: a condição e a mudança de status acontecem no mesmo UPDATE,
     * então, entre dois robôs concorrentes, só um recebe 1 como retorno.
     *
     * @param limiteAbandono reservas anteriores a este instante são consideradas abandonadas
     * @return 1 se a reserva foi obtida, 0 caso contrário
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
            update Chamado c
               set c.status = br.com.triagem.robo.dominio.StatusChamado.EM_PROCESSAMENTO,
                   c.execucaoId = :execucaoId,
                   c.processamentos = c.processamentos + 1,
                   c.atualizadoEm = :agora
             where c.numero = :numero
               and (c.status = br.com.triagem.robo.dominio.StatusChamado.FALHA
                    or (c.status = br.com.triagem.robo.dominio.StatusChamado.EM_PROCESSAMENTO
                        and c.atualizadoEm < :limiteAbandono))
            """)
    int reservarParaReprocessamento(String numero, Long execucaoId, Instant agora, Instant limiteAbandono);
}
