package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.application.SessaoHistorico;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Sessão de foco encerrada no histórico, com duração trabalhada do servidor.")
public record SessaoHistoricoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID tarefaId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String tarefaTitulo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant iniciadaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant encerradaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long duracaoTrabalhadaMs) {

  public static SessaoHistoricoResposta de(SessaoHistorico historico) {
    return new SessaoHistoricoResposta(
        historico.id(),
        historico.tarefaId(),
        historico.tarefaTitulo(),
        historico.iniciadaEm(),
        historico.encerradaEm(),
        historico.duracaoTrabalhadaMs());
  }
}
