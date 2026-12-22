package br.com.triagem.robo.persistencia;

import br.com.triagem.robo.dominio.StatusEnvio;
import br.com.triagem.robo.dominio.TipoAlerta;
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
@Table(name = "alerta")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "execucao_id", nullable = false)
    private Long execucaoId;

    @Column(name = "numero_chamado", length = 50)
    private String numeroChamado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoAlerta tipo;

    @Column(nullable = false, length = 2000)
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_envio", nullable = false, length = 20)
    private StatusEnvio statusEnvio;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Alerta() {
    }

    public Alerta(Long execucaoId, String numeroChamado, TipoAlerta tipo, String mensagem, Instant criadoEm) {
        this.execucaoId = execucaoId;
        this.numeroChamado = numeroChamado;
        this.tipo = tipo;
        this.mensagem = mensagem;
        this.statusEnvio = StatusEnvio.PENDENTE;
        this.criadoEm = criadoEm;
    }

    public void registrarEnvio(StatusEnvio resultado) {
        this.statusEnvio = resultado;
    }

    public String getNumeroChamado() {
        return numeroChamado;
    }

    public TipoAlerta getTipo() {
        return tipo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public StatusEnvio getStatusEnvio() {
        return statusEnvio;
    }
}
