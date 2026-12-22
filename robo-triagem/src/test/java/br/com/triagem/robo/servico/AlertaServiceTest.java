package br.com.triagem.robo.servico;

import static br.com.triagem.robo.Cenarios.EXECUCAO_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.triagem.robo.Cenarios;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.dominio.StatusEnvio;
import br.com.triagem.robo.dominio.TipoAlerta;
import br.com.triagem.robo.persistencia.Alerta;
import br.com.triagem.robo.persistencia.AlertaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

@ExtendWith(MockitoExtension.class)
class AlertaServiceTest {

    @Mock
    private AlertaRepository repositorio;
    @Mock
    private NotificadorWebhook webhook;

    private AlertaService alertas;

    @BeforeEach
    void preparar() {
        alertas = new AlertaService(repositorio, webhook, Cenarios.RELOGIO);
    }

    @Test
    @DisplayName("Prioridade CRITICA grava o alerta, chama o webhook e registra o envio")
    void chamadoCritico() {
        when(repositorio.save(any())).then(returnsFirstArg());
        when(webhook.enviar(anyString())).thenReturn(StatusEnvio.ENVIADO);

        alertas.avaliarClassificacao(EXECUCAO_ID, "CH-1", Cenarios.classificacao(Prioridade.CRITICA));

        InOrder ordem = inOrder(repositorio, webhook);
        ordem.verify(repositorio).save(any());
        ordem.verify(webhook).enviar(contains("CH-1"));
        ordem.verify(repositorio).save(any());

        Alerta alerta = ultimoAlertaSalvo(2);
        assertThat(alerta.getTipo()).isEqualTo(TipoAlerta.CHAMADO_CRITICO);
        assertThat(alerta.getStatusEnvio()).isEqualTo(StatusEnvio.ENVIADO);
    }

    @ParameterizedTest
    @EnumSource(value = Prioridade.class, names = "CRITICA", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Demais prioridades não geram alerta")
    void prioridadesSemAlerta(Prioridade prioridade) {
        alertas.avaliarClassificacao(EXECUCAO_ID, "CH-1", Cenarios.classificacao(prioridade));

        verifyNoInteractions(repositorio, webhook);
    }

    @Test
    @DisplayName("Chamado que falhou gera alerta com o motivo, mesmo sem webhook configurado")
    void falhaDeProcessamento() {
        when(repositorio.save(any())).then(returnsFirstArg());
        when(webhook.enviar(anyString())).thenReturn(StatusEnvio.NAO_CONFIGURADO);

        alertas.alertarFalhaChamado(EXECUCAO_ID, "CH-2", "Gemini respondeu HTTP 503");

        Alerta alerta = ultimoAlertaSalvo(2);
        assertThat(alerta.getTipo()).isEqualTo(TipoAlerta.FALHA_PROCESSAMENTO);
        assertThat(alerta.getNumeroChamado()).isEqualTo("CH-2");
        assertThat(alerta.getMensagem()).contains("HTTP 503");
        assertThat(alerta.getStatusEnvio()).isEqualTo(StatusEnvio.NAO_CONFIGURADO);
    }

    @Test
    @DisplayName("Com o banco fora do ar, o webhook ainda é acionado")
    void bancoIndisponivel() {
        when(repositorio.save(any())).thenThrow(new DataAccessResourceFailureException("sem conexão"));
        when(webhook.enviar(anyString())).thenReturn(StatusEnvio.ENVIADO);

        assertThatCode(() -> alertas.alertarFalhaExecucao(EXECUCAO_ID, "sem conexão")).doesNotThrowAnyException();

        verify(webhook).enviar(anyString());
    }

    private Alerta ultimoAlertaSalvo(int gravacoes) {
        ArgumentCaptor<Alerta> captor = ArgumentCaptor.forClass(Alerta.class);
        verify(repositorio, times(gravacoes)).save(captor.capture());
        return captor.getValue();
    }
}
