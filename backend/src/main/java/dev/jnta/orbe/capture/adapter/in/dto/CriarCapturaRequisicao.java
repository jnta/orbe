package dev.jnta.orbe.capture.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(
    description =
        "Texto em português para interpretar como rascunho de captura, com chave de idempotência"
            + " fornecida pelo cliente.")
public record CriarCapturaRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "Texto original em português (até 4000 caracteres). Não é alterado pelas edições"
                    + " dos itens.",
            maxLength = 4000,
            example = "Estudar 40 min de estatística; ligar para o dentista")
        @NotBlank(message = "O texto da captura é obrigatório.")
        @Size(max = 4000, message = "O texto da captura deve ter no máximo 4000 caracteres.")
        String texto,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "Chave de idempotência da criação; reenviar com o mesmo texto devolve o mesmo"
                    + " rascunho sem duplicar itens.",
            maxLength = 120,
            example = "3f0b7c1e-6f2a-4f70-9b8b-0c1d2e3f4a5b")
        @NotBlank(message = "A chave de idempotência é obrigatória.")
        @Size(max = 120, message = "A chave de idempotência deve ter no máximo 120 caracteres.")
        String chaveIdempotencia) {}
