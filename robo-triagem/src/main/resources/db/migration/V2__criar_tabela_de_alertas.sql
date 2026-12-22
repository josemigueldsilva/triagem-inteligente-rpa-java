CREATE TABLE alerta (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    execucao_id    BIGINT        NOT NULL,
    -- Nulo quando o alerta é da execução inteira (ex.: portal fora do ar)
    numero_chamado VARCHAR(50)   NULL,
    tipo           VARCHAR(30)   NOT NULL,
    mensagem       VARCHAR(2000) NOT NULL,
    status_envio   VARCHAR(20)   NOT NULL,
    criado_em      DATETIME(6)   NOT NULL,
    CONSTRAINT pk_alerta PRIMARY KEY (id),
    CONSTRAINT fk_alerta_execucao FOREIGN KEY (execucao_id) REFERENCES execucao (id)
);

CREATE INDEX idx_alerta_chamado ON alerta (numero_chamado);
