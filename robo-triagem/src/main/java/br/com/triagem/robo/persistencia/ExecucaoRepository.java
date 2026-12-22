package br.com.triagem.robo.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExecucaoRepository extends JpaRepository<Execucao, Long> {
}
