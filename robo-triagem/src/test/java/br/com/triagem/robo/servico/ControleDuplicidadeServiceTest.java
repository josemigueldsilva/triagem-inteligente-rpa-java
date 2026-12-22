package br.com.triagem.robo.servico;

import static br.com.triagem.robo.Cenarios.AGORA;
import static br.com.triagem.robo.Cenarios.EXECUCAO_ID;
import static br.com.triagem.robo.Cenarios.RELOGIO;
import static br.com.triagem.robo.Cenarios.RESUMO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.dominio.DecisaoProcessamento;
import br.com.triagem.robo.dominio.OrigemClassificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.ResultadoClassificacao;
import br.com.triagem.robo.dominio.StatusChamado;
import br.com.triagem.robo.persistencia.Chamado;
import br.com.triagem.robo.persistencia.ChamadoRepository;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ControleDuplicidadeServiceTest {

    @Mock
    private ChamadoRepository repositorio;

    private ControleDuplicidadeService duplicidade;

    @BeforeEach
    void preparar() {
        duplicidade = new ControleDuplicidadeService(repositorio, RELOGIO, Cenarios.propriedades());
    }

    @Test
    @DisplayName("Chamado inédito é inserido como EM_PROCESSAMENTO e liberado")
    void chamadoNovo() {
        when(repositorio.findByNumero("CH-1")).thenReturn(Optional.empty());

        assertThat(duplicidade.reservar(RESUMO, EXECUCAO_ID)).isEqualTo(DecisaoProcessamento.PROCESSAR);

        ArgumentCaptor<Chamado> salvo = ArgumentCaptor.forClass(Chamado.class);
        verify(repositorio).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getNumero()).isEqualTo("CH-1");
        assertThat(salvo.getValue().getStatus()).isEqualTo(StatusChamado.EM_PROCESSAMENTO);
    }

    @Test
    @DisplayName("Chamado concluído nunca é reprocessado")
    void chamadoConcluido() {
        Chamado concluido = new Chamado(RESUMO, 1L, AGORA);
        concluido.concluir(Cenarios.COLETADO, new ResultadoClassificacao(
                Cenarios.classificacao(Prioridade.MEDIA), OrigemClassificacao.MOCK), AGORA);
        when(repositorio.findByNumero("CH-1")).thenReturn(Optional.of(concluido));

        assertThat(duplicidade.reservar(RESUMO, EXECUCAO_ID)).isEqualTo(DecisaoProcessamento.JA_CONCLUIDO);

        verifyNoMoreInteractions(repositorio);
    }

    @Test
    @DisplayName("Chamado que falhou antes é reservado de novo, com limite de abandono de 10 minutos")
    void chamadoComFalhaAnterior() {
        Chamado comFalha = new Chamado(RESUMO, 1L, AGORA);
        comFalha.registrarFalha("timeout", AGORA);
        when(repositorio.findByNumero("CH-1")).thenReturn(Optional.of(comFalha));
        when(repositorio.reservarParaReprocessamento(
                "CH-1", EXECUCAO_ID, AGORA, AGORA.minus(Duration.ofMinutes(10)))).thenReturn(1);

        assertThat(duplicidade.reservar(RESUMO, EXECUCAO_ID)).isEqualTo(DecisaoProcessamento.PROCESSAR);

        verify(repositorio, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Reserva ativa de outro robô é respeitada")
    void reservadoPorOutro() {
        when(repositorio.findByNumero("CH-1")).thenReturn(Optional.of(new Chamado(RESUMO, 1L, AGORA)));
        when(repositorio.reservarParaReprocessamento(any(), any(), any(), any())).thenReturn(0);

        assertThat(duplicidade.reservar(RESUMO, EXECUCAO_ID))
                .isEqualTo(DecisaoProcessamento.EM_PROCESSAMENTO_POR_OUTRO);
    }

    @Test
    @DisplayName("Na corrida pelo INSERT, a chave única define quem processa")
    void corridaNoInsert() {
        when(repositorio.findByNumero("CH-1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new Chamado(RESUMO, 99L, AGORA)));
        when(repositorio.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk_chamado_numero"));

        assertThat(duplicidade.reservar(RESUMO, EXECUCAO_ID))
                .isEqualTo(DecisaoProcessamento.EM_PROCESSAMENTO_POR_OUTRO);
    }

    @Test
    @DisplayName("Violação de integridade por outro motivo não é disfarçada de duplicidade")
    void outraViolacaoDeIntegridade() {
        when(repositorio.findByNumero("CH-1")).thenReturn(Optional.empty());
        when(repositorio.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("titulo muito longo"));

        assertThatThrownBy(() -> duplicidade.reservar(RESUMO, EXECUCAO_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
