CREATE TABLE execucao (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    status            VARCHAR(30)  NOT NULL,
    iniciada_em       DATETIME(6)  NOT NULL,
    finalizada_em     DATETIME(6)  NULL,
    total_lido        INT          NOT NULL DEFAULT 0,
    total_sucesso     INT          NOT NULL DEFAULT 0,
    total_falha       INT          NOT NULL DEFAULT 0,
    total_ignorado    INT          NOT NULL DEFAULT 0,
    caminho_relatorio VARCHAR(500) NULL,
    CONSTRAINT pk_execucao PRIMARY KEY (id)
);

CREATE TABLE chamado (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    numero               VARCHAR(50)   NOT NULL,
    titulo               VARCHAR(255)  NOT NULL,
    solicitante          VARCHAR(150)  NULL,
    setor                VARCHAR(100)  NULL,
    descricao            TEXT          NULL,
    status               VARCHAR(30)   NOT NULL,
    categoria            VARCHAR(30)   NULL,
    prioridade           VARCHAR(20)   NULL,
    resumo_executivo     TEXT          NULL,
    acao_sugerida        TEXT          NULL,
    origem_classificacao VARCHAR(20)   NULL,
    processamentos       INT           NOT NULL DEFAULT 1,
    ultimo_erro          VARCHAR(1000) NULL,
    execucao_id          BIGINT        NOT NULL,
    criado_em            DATETIME(6)   NOT NULL,
    atualizado_em        DATETIME(6)   NOT NULL,
    CONSTRAINT pk_chamado PRIMARY KEY (id),
    -- Garantia final de idempotência: vale mesmo com dois robôs rodando ao mesmo tempo
    CONSTRAINT uk_chamado_numero UNIQUE (numero),
    CONSTRAINT fk_chamado_execucao FOREIGN KEY (execucao_id) REFERENCES execucao (id)
);

CREATE INDEX idx_chamado_status ON chamado (status, atualizado_em);
