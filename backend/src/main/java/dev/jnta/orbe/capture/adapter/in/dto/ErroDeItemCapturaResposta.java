package dev.jnta.orbe.capture.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Erro de validação de um campo do item da captura.")
public record ErroDeItemCapturaResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Campo inválido: titulo, estimativaMinutos ou referenciaUrl.",
            example = "titulo")
        String campo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Mensagem legível do erro.",
            example = "Informe um título para o item.")
        String mensagem) {}
