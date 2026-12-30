-- study: itens da fila de estudos e metadados de revisão das sessões.
-- Tabelas de propriedade exclusiva do módulo study. A tarefa compartilhada (tarefa_id) e a sessão
-- de foco (sessao_foco_id) são referenciadas por id via API pública de tasks; não há FK entre
-- tabelas de módulos diferentes e nenhum cálculo de intervalo/tempo é duplicado aqui.
CREATE TABLE study_itens (
    id uuid PRIMARY KEY,
    tarefa_id uuid NOT NULL UNIQUE,
    titulo varchar(200) NOT NULL CHECK (btrim(titulo) <> ''),
    estimativa_minutos integer,
    referencia_url varchar(2000),
    posicao integer NOT NULL CHECK (posicao >= 0),
    status varchar(16) NOT NULL CHECK (status IN ('na_fila', 'em_foco', 'concluido')),
    proxima_revisao date,
    criado_em timestamptz NOT NULL,
    atualizado_em timestamptz NOT NULL,
    versao bigint NOT NULL DEFAULT 0 CHECK (versao >= 0),
    removido_em timestamptz,
    CONSTRAINT ck_study_itens_estimativa
        CHECK (estimativa_minutos IS NULL OR (estimativa_minutos >= 1 AND estimativa_minutos <= 1440))
);

CREATE INDEX ix_study_itens_fila
    ON study_itens (posicao, criado_em, id)
    WHERE removido_em IS NULL;

CREATE TABLE study_sessoes (
    id uuid PRIMARY KEY,
    item_id uuid NOT NULL REFERENCES study_itens (id) ON DELETE CASCADE,
    sessao_foco_id uuid NOT NULL UNIQUE,
    decisao_conclusao varchar(16) NOT NULL
        CHECK (decisao_conclusao IN ('nao_informar', 'concluir', 'continua')),
    dificuldade varchar(24),
    criada_em timestamptz NOT NULL,
    CONSTRAINT ck_study_sessoes_dificuldade
        CHECK (dificuldade IS NULL OR dificuldade IN ('tranquila', 'alguma_dificuldade', 'dificil'))
);

CREATE INDEX ix_study_sessoes_item
    ON study_sessoes (item_id, criada_em);
