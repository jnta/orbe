-- capture: rascunhos de captura textual, itens editáveis e histórico idempotente de confirmação.
-- Tabelas de propriedade exclusiva do módulo capture.
CREATE TABLE capture_capturas (
    id uuid PRIMARY KEY,
    chave_idempotencia varchar(120) NOT NULL UNIQUE,
    texto_original text NOT NULL CHECK (btrim(texto_original) <> ''),
    status varchar(16) NOT NULL CHECK (status IN ('aberta', 'confirmada')),
    criada_em timestamptz NOT NULL,
    atualizada_em timestamptz NOT NULL
);

-- Política deste recorte: no máximo um rascunho aberto por vez.
CREATE UNIQUE INDEX ux_capture_capturas_uma_aberta
    ON capture_capturas ((CASE WHEN status = 'aberta' THEN 1 END))
    WHERE status = 'aberta';

CREATE TABLE capture_itens (
    id uuid PRIMARY KEY,
    captura_id uuid NOT NULL REFERENCES capture_capturas (id) ON DELETE CASCADE,
    ordem integer NOT NULL CHECK (ordem >= 0),
    trecho text NOT NULL,
    tipo varchar(12) NOT NULL CHECK (tipo IN ('tarefa', 'estudo')),
    titulo text NOT NULL,
    estimativa_minutos integer,
    referencia_url text,
    origem_ambigua boolean NOT NULL DEFAULT false,
    ambiguidade_resolvida boolean NOT NULL DEFAULT false,
    forcar_novo boolean NOT NULL DEFAULT false,
    criado_em timestamptz NOT NULL,
    atualizado_em timestamptz NOT NULL,
    CONSTRAINT ux_capture_itens_captura_ordem UNIQUE (captura_id, ordem)
);

CREATE TABLE capture_confirmacoes (
    chave_idempotencia varchar(120) PRIMARY KEY,
    captura_id uuid NOT NULL REFERENCES capture_capturas (id) ON DELETE CASCADE,
    criada_em timestamptz NOT NULL
);

CREATE TABLE capture_itens_criados (
    chave_confirmacao varchar(120) NOT NULL
        REFERENCES capture_confirmacoes (chave_idempotencia) ON DELETE CASCADE,
    ordem integer NOT NULL CHECK (ordem >= 0),
    tipo varchar(12) NOT NULL CHECK (tipo IN ('tarefa', 'estudo')),
    titulo text NOT NULL,
    referencia_id uuid NOT NULL,
    criado_em timestamptz NOT NULL,
    PRIMARY KEY (chave_confirmacao, ordem)
);

CREATE INDEX ix_capture_itens_captura_ordem ON capture_itens (captura_id, ordem);
