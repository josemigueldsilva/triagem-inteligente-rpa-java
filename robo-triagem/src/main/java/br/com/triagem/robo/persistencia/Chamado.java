package br.com.triagem.robo.persistencia;

import br.com.triagem.robo.dominio.Categoria;
import br.com.triagem.robo.dominio.ChamadoColetado;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.dominio.ResumoChamado;
import br.com.triagem.robo.dominio.StatusChamado;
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
@Table(name = "chamado")
public class Chamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String numero;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 150)
    private String solicitante;

    @Column(length = 100)
    private String setor;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusChamado status;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Prioridade prioridade;

    @Column(name = "resumo_executivo", columnDefinition = "TEXT")
    private String resumoExecutivo;

    @Column(name = "acao_sugerida", columnDefinition = "TEXT")
    private String acaoSugerida;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_classificacao", length = 20)
    private OrigemClassificacao origemClassificacao;

    /** Quantas execuções já tentaram este chamado. */
    @Column(nullable = false)
    private int processamentos;

    @Column(name = "ultimo_erro", length = 1000)
    private String ultimoErro;

    @Column(name = "execucao_id", nullable = false)
    private Long execucaoId;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected Chamado() {
    }

    public Chamado(ResumoChamado resumo, Long execucaoId, Instant agora) {
        this.numero = resumo.numero();
        this.titulo = resumo.titulo();
        this.status = StatusChamado.EM_PROCESSAMENTO;
        this.processamentos = 1;
        this.execucaoId = execucaoId;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    public void concluir(ChamadoColetado coletado, ResultadoClassificacao resultado, Instant agora) {
        Classificacao classificacao = resultado.classificacao();
        this.titulo = coletado.titulo();
        this.solicitante = coletado.solicitante();
        this.setor = coletado.setor();
        this.descricao = coletado.descricao();
        this.categoria = classificacao.categoria();
        this.prioridade = classificacao.prioridade();
        this.resumoExecutivo = classificacao.resumoExecutivo();
        this.acaoSugerida = classificacao.acaoSugerida();
        this.origemClassificacao = resultado.origem();
        this.status = StatusChamado.CONCLUIDO;
        this.ultimoErro = null;
        this.atualizadoEm = agora;
    }

    public void registrarFalha(String erro, Instant agora) {
        this.status = StatusChamado.FALHA;
        this.ultimoErro = erro;
        this.atualizadoEm = agora;
    }

    public String getNumero() {
        return numero;
    }

    public StatusChamado getStatus() {
        return status;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Prioridade getPrioridade() {
        return prioridade;
    }

    public OrigemClassificacao getOrigemClassificacao() {
        return origemClassificacao;
    }

    public String getUltimoErro() {
        return ultimoErro;
    }
}
