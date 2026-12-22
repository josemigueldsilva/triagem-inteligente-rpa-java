package br.com.triagem.robo.coleta;

import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.ResumoChamado;
import java.util.List;

/** O que a triagem precisa do portal, sem saber que existe um navegador por trás. */
public interface PortalChamados {

    List<ResumoChamado> listarPendentes();

    ChamadoColetado lerDetalhe(String numero);

    void encerrar();
}
