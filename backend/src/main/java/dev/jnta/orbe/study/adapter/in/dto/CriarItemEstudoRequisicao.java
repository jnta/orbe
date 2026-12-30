package dev.jnta.orbe.study.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

@Schema(description = "Dados para criar um item de estudo e a tarefa compartilhada associada.")
public record CriarItemEstudoRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Título obrigatório, até 200 caracteres.",
            example = "Estatística — distribuições")
        @NotBlank(message = "O título do item de estudo é obrigatório.")
        @Size(max = 200, message = "O título do item de estudo deve ter no máximo 200 caracteres.")
        String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description = "Duração estimada em minutos (inteiro entre 1 e 1440), ou null.")
        @Min(value = 1, message = "Informe uma duração inteira em minutos entre 1 e 1440.")
        @Max(value = 1440, message = "Informe uma duração inteira em minutos entre 1 e 1440.")
        @Nullable Integer estimativaMinutos,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description = "Referência externa http(s) opcional.",
            example = "https://exemplo.org/material")
        @Size(max = 2000, message = "A referência externa deve ter no máximo 2000 caracteres.")
        @Nullable String referenciaUrl,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description =
                "Próxima revisão manual opcional (data ISO yyyy-MM-dd). Não é preenchida"
                    + " automaticamente pelo servidor.",
            example = "2027-01-06")
        @Nullable LocalDate proximaRevisao) {}
