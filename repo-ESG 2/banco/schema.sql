CREATE TABLE IF NOT EXISTS indicador (
    id          BIGSERIAL PRIMARY KEY,
    codigo      VARCHAR(10)  NOT NULL UNIQUE,
    nome        VARCHAR(120) NOT NULL,
    pilar       VARCHAR(12)  NOT NULL CHECK (pilar IN ('AMBIENTAL','SOCIAL','GOVERNANCA')),
    unidade     VARCHAR(20)  NOT NULL,
    agregacao   VARCHAR(5)   NOT NULL CHECK (agregacao IN ('SOMA','MEDIA')),
    referencia  VARCHAR(200),
    descricao   VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS meta (
    id            BIGSERIAL PRIMARY KEY,
    tipo          VARCHAR(10)  NOT NULL CHECK (tipo IN ('REDUCAO','AUMENTO','LIMITE')),
    indicador_id  BIGINT       NOT NULL REFERENCES indicador(id),
    descricao     VARCHAR(300) NOT NULL,
    valor_base    DOUBLE PRECISION NOT NULL,
    periodo_base  CHAR(7)      NOT NULL,
    valor_alvo    DOUBLE PRECISION NOT NULL,
    prazo         CHAR(7)      NOT NULL,
    peso          SMALLINT     NOT NULL CHECK (peso BETWEEN 1 AND 3),
    acao_sugerida VARCHAR(500),
    alinhamento   VARCHAR(300)
);

CREATE TABLE IF NOT EXISTS medicao (
    id             BIGSERIAL PRIMARY KEY,
    indicador_id   BIGINT       NOT NULL REFERENCES indicador(id),
    periodo        CHAR(7)      NOT NULL,
    valor          DOUBLE PRECISION NOT NULL,
    origem         VARCHAR(10)  NOT NULL,
    observacao     VARCHAR(300),
    registrado_em  TIMESTAMP WITH TIME ZONE,
    status         VARCHAR(12)  NOT NULL,
    motivo_status  VARCHAR(300),
    hash_anterior  CHAR(64),
    hash           CHAR(64)
);

CREATE INDEX IF NOT EXISTS idx_medicao_indicador_periodo ON medicao (indicador_id, periodo);
