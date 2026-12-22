package br.com.triagem.robo.dominio;

public enum OrigemClassificacao {
    GEMINI,
    MOCK,
    /** O Gemini falhou e a regra local assumiu. Permite revisar depois o que não passou pela IA. */
    MOCK_FALLBACK
}
