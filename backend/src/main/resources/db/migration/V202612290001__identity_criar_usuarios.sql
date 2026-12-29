-- identity: usuário único provisionado localmente (sem registro público).
CREATE TABLE identity_usuarios (
    id uuid PRIMARY KEY,
    username varchar(120) NOT NULL UNIQUE,
    senha_hash text NOT NULL,
    criado_em timestamptz NOT NULL
);
