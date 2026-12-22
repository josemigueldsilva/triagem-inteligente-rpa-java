package br.com.triagem.robo.servico;

import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.persistencia.Chamado;
import br.com.triagem.robo.persistencia.ChamadoRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Grava o desfecho de um chamado já reservado. */
@Service
public class RegistroChamadoService {

    private final ChamadoRepository repositorio;
    private final Clock relogio;

    public RegistroChamadoService(ChamadoRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Transactional
    public void concluir(ChamadoColetado coletado, ResultadoClassificacao resultado) {
        buscar(coletado.numero()).concluir(coletado, resultado, relogio.instant());
    }

    @Transactional
    public void registrarFalha(String numero, String erro) {
        buscar(numero).registrarFalha(erro, relogio.instant());
    }

    private Chamado buscar(String numero) {
        return repositorio.findByNumero(numero)
                .orElseThrow(() -> new IllegalStateException("Chamado não reservado: " + numero));
    }
}
