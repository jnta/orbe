package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.domain.Tarefa;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Tarefa compartilhada do Orbe.")
public record TarefaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Estado da tarefa: aberta ou concluida.",
            allowableValues = {"aberta", "concluida"})
        String status,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant criadaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant atualizadaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long versao) {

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
