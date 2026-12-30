package dev.jnta.orbe.study.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Movimentação adjacente de um item na fila de estudos.")
public record MoverItemEstudoRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Direção do movimento: cima ou baixo.",
            allowableValues = {"cima", "baixo"},
            example = "cima")
        @NotBlank(message = "Informe a direção do movimento.")
        @Pattern(regexp = "cima|baixo", message = "A direção deve ser cima ou baixo.")
        String direcao) {}
