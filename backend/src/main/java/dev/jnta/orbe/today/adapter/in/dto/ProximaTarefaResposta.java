package dev.jnta.orbe.today.adapter.in.dto;

import dev.jnta.orbe.tasks.TarefaAbertaResumo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Próxima tarefa aberta (tarefa aberta mais antiga por ordem de criação).")
public record ProximaTarefaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String titulo) {

  public static ProximaTarefaResposta de(TarefaAbertaResumo tarefa) {
    return new ProximaTarefaResposta(tarefa.id(), tarefa.titulo());
  }
}
