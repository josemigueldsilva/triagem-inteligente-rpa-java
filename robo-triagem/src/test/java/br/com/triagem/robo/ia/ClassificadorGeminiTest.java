package br.com.triagem.robo.ia;

import static br.com.triagem.robo.Cenarios.COLETADO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import br.com.triagem.robo.dominio.Categoria;
import br.com.triagem.robo.dominio.Classificacao;
import br.com.triagem.robo.dominio.Prioridade;
import br.com.triagem.robo.excecao.FalhaPermanenteException;
import br.com.triagem.robo.excecao.FalhaTemporariaException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ClassificadorGeminiTest {

    private static final String URL = "http://gemini/v1beta/models/modelo-teste:generateContent";

    private final ObjectMapper json = new ObjectMapper();
    private final RestClient.Builder http = RestClient.builder().baseUrl("http://gemini");
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(http).build();
    private final ClassificadorGemini gemini = new ClassificadorGemini(http.build(), "modelo-teste", json);

    @Test
    @DisplayName("Pede JSON com schema e converte a resposta")
    void respostaValida() throws Exception {
        String esquema = "$.generationConfig.responseFormat.text";
        servidor.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath(esquema + ".mimeType").value("APPLICATION_JSON"))
                .andExpect(jsonPath(esquema + ".schema.properties.prioridade.enum.length()").value(4))
                .andRespond(withSuccess(envelope("""
                        {"categoria":"JURIDICO","prioridade":"CRITICA",
                         "resumoExecutivo":"Intimação recebida.","acaoSugerida":"Acionar o Jurídico."}
                        """), MediaType.APPLICATION_JSON));

        assertThat(gemini.classificar(COLETADO)).isEqualTo(new Classificacao(
                Categoria.JURIDICO, Prioridade.CRITICA, "Intimação recebida.", "Acionar o Jurídico."));
    }

    @ParameterizedTest
    @ValueSource(ints = {408, 429, 500, 503})
    @DisplayName("Indisponibilidade e limite de uso são falhas temporárias")
    void falhasTemporarias(int status) {
        servidor.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.valueOf(status)));

        assertThatThrownBy(() -> gemini.classificar(COLETADO)).isInstanceOf(FalhaTemporariaException.class);
    }

    @Test
    @DisplayName("Chave inválida é falha permanente e preserva o motivo")
    void chaveInvalida() {
        servidor.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"message\":\"API key not valid\"}}"));

        assertThatThrownBy(() -> gemini.classificar(COLETADO))
                .isInstanceOf(FalhaPermanenteException.class)
                .hasMessageContaining("API key not valid");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "isto não é JSON",
            "{\"categoria\":\"INEXISTENTE\",\"prioridade\":\"ALTA\",\"resumoExecutivo\":\"a\",\"acaoSugerida\":\"b\"}",
            "{\"categoria\":\"JURIDICO\",\"prioridade\":\"ALTA\",\"resumoExecutivo\":\"a\"}"})
    @DisplayName("Resposta fora do contrato é recusada e pode ser repetida")
    void respostaForaDoContrato(String texto) throws Exception {
        servidor.expect(requestTo(URL)).andRespond(withSuccess(envelope(texto), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> gemini.classificar(COLETADO)).isInstanceOf(FalhaTemporariaException.class);
    }

    @Test
    @DisplayName("Conteúdo bloqueado pelo filtro de segurança é falha permanente")
    void conteudoBloqueado() {
        servidor.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> gemini.classificar(COLETADO))
                .isInstanceOf(FalhaPermanenteException.class)
                .hasMessageContaining("SAFETY");
    }

    private String envelope(String texto) throws Exception {
        return json.writeValueAsString(Map.of("candidates", List.of(Map.of(
                "finishReason", "STOP",
                "content", Map.of("parts", List.of(Map.of("text", texto)))))));
    }
}
