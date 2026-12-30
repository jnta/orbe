package dev.jnta.orbe.capture.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Chave de idempotência da confirmação explícita de itens prontos.")
public record ConfirmarCapturaRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "Chave de idempotência da confirmação; reenviar a mesma chave devolve o resultado"
                    + " salvo sem criar itens de novo.",
            maxLength = 120,
            example = "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d")
        @NotBlank(message = "A chave de confirmação é obrigatória.")
        @Size(max = 120, message = "A chave de confirmação deve ter no máximo 120 caracteres.")
        String chaveIdempotencia) {}
