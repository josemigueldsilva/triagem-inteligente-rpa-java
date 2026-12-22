package br.com.triagem.robo.ia;

import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.OrigemClassificacao;

public interface ClassificadorIa {

    Classificacao classificar(ChamadoColetado chamado);

    OrigemClassificacao origem();
}
