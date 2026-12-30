package dev.jnta.orbe.today.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

@Schema(description = "Dados para criar um compromisso no dia local de hoje.")
public record CriarCompromissoRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Título obrigatório, até 120 caracteres.",
            maxLength = 120,
            example = "Consulta de rotina")
        @NotBlank(message = "Informe o título do compromisso.")
        @Size(max = 120, message = "O título do compromisso deve ter no máximo 120 caracteres.")
        String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Horário de início no formato HH:mm.",
            pattern = "^([01]\\d|2[0-3]):[0-5]\\d$",
            example = "14:00")
        @NotBlank(message = "Informe o horário de início.")
        @Pattern(
            regexp = "^([01]\\d|2[0-3]):[0-5]\\d$",
            message = "Informe o início no formato HH:mm.")
        String inicio,
    @Schema(
            description = "Horário de fim opcional, HH:mm, estritamente posterior ao início.",
            nullable = true,
            pattern = "^([01]\\d|2[0-3]):[0-5]\\d$",
            example = "15:30")
        @Pattern(
            regexp = "^([01]\\d|2[0-3]):[0-5]\\d$",
            message = "Informe o fim no formato HH:mm.")
        @Nullable String fim) {}
