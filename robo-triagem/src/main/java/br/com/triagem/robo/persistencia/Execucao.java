package br.com.triagem.robo.persistencia;

import br.com.triagem.robo.dominio.StatusExecucao;
import br.com.triagem.robo.dominio.ResumoExecucao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "execucao")
public class Execucao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusExecucao status;

    @Column(name = "iniciada_em", nullable = false)
    private Instant iniciadaEm;

    @Column(name = "finalizada_em")
    private Instant finalizadaEm;

    @Column(name = "total_lido", nullable = false)
    private int totalLido;

    @Column(name = "total_sucesso", nullable = false)
    private int totalSucesso;

    @Column(name = "total_falha", nullable = false)
    private int totalFalha;

    @Column(name = "total_ignorado", nullable = false)
    private int totalIgnorado;

    @Column(name = "caminho_relatorio", length = 500)
    private String caminhoRelatorio;

    protected Execucao() {
    }

    public Execucao(Instant iniciadaEm) {
        this.status = StatusExecucao.EM_ANDAMENTO;
        this.iniciadaEm = iniciadaEm;
    }

    public void finalizar(ResumoExecucao resumo, String caminhoRelatorio) {
        this.status = resumo.status();
        this.finalizadaEm = resumo.finalizadaEm();
        this.totalLido = resumo.totalLido();
        this.totalSucesso = resumo.totalSucesso();
        this.totalFalha = resumo.totalFalha();
        this.totalIgnorado = resumo.totalIgnorado();
        this.caminhoRelatorio = caminhoRelatorio;
    }

    public Long getId() {
        return id;
    }

    public StatusExecucao getStatus() {
        return status;
    }

    public Instant getIniciadaEm() {
        return iniciadaEm;
    }

    public String getCaminhoRelatorio() {
        return caminhoRelatorio;
    }
}
