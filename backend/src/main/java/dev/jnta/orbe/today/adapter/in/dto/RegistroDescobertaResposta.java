package dev.jnta.orbe.today.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "Registro diário de foco que originou a descoberta contextual.")
public record RegistroDescobertaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate dia,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Semana a que o registro pertence: atual (7 dias até ontem) ou anterior.",
            allowableValues = {"atual", "anterior"})
        String semana,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tempo de foco trabalhado no dia em ms.")
        long duracaoMs) {}
