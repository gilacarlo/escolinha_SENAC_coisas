
-- banco: "testdb"
CREATE DATABASE IF NOT EXISTS testdb
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE testdb;

CREATE TABLE IF NOT EXISTS robo (
    codigo    INT          NOT NULL,
    nome      VARCHAR(100) NOT NULL,
    tipo      VARCHAR(11)  NOT NULL,    
    ataque    INT          NOT NULL,
    defesa    INT          NOT NULL,
    energia   INT          NOT NULL DEFAULT 100,
    vitorias  INT          NOT NULL DEFAULT 0,
    derrotas  INT          NOT NULL DEFAULT 0,
    empates   INT          NOT NULL DEFAULT 0,
    folgas    INT          NOT NULL DEFAULT 0,
    pontos    INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_robo          PRIMARY KEY (codigo),  -- impede códigos duplicados
    CONSTRAINT ck_robo_codigo   CHECK (codigo > 0),
    CONSTRAINT ck_robo_nome     CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT ck_robo_tipo     CHECK (tipo IN ('OFENSIVO', 'DEFENSIVO', 'EQUILIBRADO')),
    CONSTRAINT ck_robo_ataque   CHECK (ataque  BETWEEN 10 AND 30),
    CONSTRAINT ck_robo_defesa   CHECK (defesa  BETWEEN 0  AND 20),
    CONSTRAINT ck_robo_energia  CHECK (energia BETWEEN 0  AND 100),
    CONSTRAINT ck_robo_historico CHECK (vitorias >= 0 AND derrotas >= 0 AND empates >= 0 AND folgas >= 0),
    CONSTRAINT ck_robo_pontos   CHECK (pontos >= 0)
) ENGINE = InnoDB; 


SELECT * FROM robo;