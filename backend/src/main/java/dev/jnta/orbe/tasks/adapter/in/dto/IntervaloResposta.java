package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.domain.IntervaloSessao;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(description = "Intervalo de trabalho ou pausa de uma sessão de foco.")
public record IntervaloResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tipo do intervalo: trabalho ou pausa.",
            allowableValues = {"trabalho", "pausa"})
        String tipo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant inicioEm,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Fim do intervalo; null enquanto o intervalo está aberto.")
        @Nullable Instant fimEm) {

  public static IntervaloResposta de(IntervaloSessao intervalo) {
    return new IntervaloResposta(
        intervalo.id(), intervalo.tipo().valor(), intervalo.inicioEm(), intervalo.fimEm());
  }
}
