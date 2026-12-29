package dev.jnta.orbe.tasks.application;

import java.time.Instant;
import java.util.UUID;

public record SessaoHistorico(
    UUID id,
    UUID tarefaId,
    String tarefaTitulo,
    Instant iniciadaEm,
    Instant encerradaEm,
    long duracaoTrabalhadaMs) {}
