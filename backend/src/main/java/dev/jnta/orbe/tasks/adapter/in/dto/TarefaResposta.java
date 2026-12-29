package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.domain.Tarefa;
import java.time.Instant;
import java.util.UUID;

public record TarefaResposta(
    UUID id, String titulo, String status, Instant criadaEm, Instant atualizadaEm, long versao) {

  public static TarefaResposta de(Tarefa tarefa) {
    return new TarefaResposta(
        tarefa.id(),
        tarefa.titulo(),
        tarefa.status().valor(),
        tarefa.criadaEm(),
        tarefa.atualizadaEm(),
        tarefa.versao());
  }
}
