-- today: agenda de compromissos do dia local (tabela de propriedade exclusiva do módulo today).
CREATE TABLE today_compromissos (
    id uuid PRIMARY KEY,
    titulo varchar(120) NOT NULL CHECK (btrim(titulo) <> ''),
    dia date NOT NULL,
    inicio time NOT NULL,
    fim time,
    criado_em timestamptz NOT NULL,
    CONSTRAINT ck_today_compromissos_fim CHECK (fim IS NULL OR fim > inicio)
);

CREATE INDEX ix_today_compromissos_dia_inicio
    ON today_compromissos (dia, inicio, criado_em);
