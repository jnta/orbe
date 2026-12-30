package dev.jnta.orbe.capture.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(description = "Rascunho de captura aberto, se houver.")
public record RascunhoResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Captura aberta ou null quando não há rascunho.")
        @Nullable CapturaResposta captura) {}
