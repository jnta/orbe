-- tasks: tarefas, sessões de foco e intervalos (trabalho/pausa).
CREATE TABLE tarefas (
    id uuid PRIMARY KEY,
    titulo varchar(200) NOT NULL CHECK (btrim(titulo) <> ''),
    status varchar(16) NOT NULL CHECK (status IN ('aberta', 'concluida')),
    criada_em timestamptz NOT NULL,
    atualizada_em timestamptz NOT NULL,
    versao bigint NOT NULL DEFAULT 0 CHECK (versao >= 0)
);

CREATE INDEX ix_tarefas_criada_em ON tarefas (criada_em DESC);

CREATE TABLE sessoes_foco (
    id uuid PRIMARY KEY,
    tarefa_id uuid NOT NULL REFERENCES tarefas (id) ON DELETE RESTRICT,
    status varchar(16) NOT NULL CHECK (status IN ('ativa', 'pausada', 'encerrada')),
    iniciada_em timestamptz NOT NULL,
    encerrada_em timestamptz,
    versao bigint NOT NULL DEFAULT 0 CHECK (versao >= 0),
    CONSTRAINT ck_sessoes_foco_encerrada_em CHECK ((status = 'encerrada') = (encerrada_em IS NOT NULL))
);

-- No máximo uma sessão aberta (ativa ou pausada) por vez.
CREATE UNIQUE INDEX ux_sessoes_foco_uma_aberta
    ON sessoes_foco ((CASE WHEN status <> 'encerrada' THEN 1 END))
    WHERE status <> 'encerrada';

CREATE INDEX ix_sessoes_foco_encerrada_em
    ON sessoes_foco (encerrada_em DESC)
    WHERE status = 'encerrada';

CREATE TABLE intervalos_sessao (
    id uuid PRIMARY KEY,
    sessao_id uuid NOT NULL REFERENCES sessoes_foco (id) ON DELETE CASCADE,
    sequencia integer NOT NULL CHECK (sequencia >= 0),
    tipo varchar(12) NOT NULL CHECK (tipo IN ('trabalho', 'pausa')),
    inicio_em timestamptz NOT NULL,
    fim_em timestamptz,
    CONSTRAINT ck_intervalos_sessao_fim CHECK (fim_em IS NULL OR fim_em >= inicio_em),
    CONSTRAINT ux_intervalos_sessao_sequencia UNIQUE (sessao_id, sequencia)
);

-- No máximo um intervalo aberto por sessão.
CREATE UNIQUE INDEX ux_intervalos_sessao_um_aberto
    ON intervalos_sessao (sessao_id)
    WHERE fim_em IS NULL;
