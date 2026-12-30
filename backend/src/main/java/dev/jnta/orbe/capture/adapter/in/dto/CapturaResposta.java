package dev.jnta.orbe.capture.adapter.in.dto;

import dev.jnta.orbe.capture.application.CapturaDetalhada;
import dev.jnta.orbe.capture.domain.Captura;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Rascunho de captura com texto original preservado e itens avaliados.")
public record CapturaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Texto original em português, preservado sem alterações.")
        String textoOriginal,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Estado da captura: aberta (rascunho) ou confirmada.",
            allowableValues = {"aberta", "confirmada"})
        String status,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant criadaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant atualizadaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemCapturaResposta> itens) {

  public static CapturaResposta de(CapturaDetalhada detalhada) {
    Captura captura = detalhada.captura();
    return new CapturaResposta(
        captura.id(),
        captura.textoOriginal(),
        captura.status().valor(),
        captura.criadaEm(),
        captura.atualizadaEm(),
        detalhada.itens().stream().map(ItemCapturaResposta::de).toList());
  }
}
