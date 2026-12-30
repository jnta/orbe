package dev.jnta.orbe.study.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

@Schema(
    description =
        "Revisão opcional ao encerrar uma sessão de estudo. Campos ausentes não alteram o item;"
            + " encerrar não conclui por padrão.")
public record EncerrarSessaoEstudoRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description =
                "Resposta a “A tarefa terminou?”: nao_informar (padrão), concluir ou continua.",
            allowableValues = {"nao_informar", "concluir", "continua"},
            example = "nao_informar")
        @Nullable String decisaoConclusao,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description = "Dificuldade percebida: tranquila, alguma_dificuldade ou dificil.",
            allowableValues = {"tranquila", "alguma_dificuldade", "dificil"},
            example = "alguma_dificuldade")
        @Nullable String dificuldade,
    @Schema(
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            nullable = true,
            description =
                "Nova próxima revisão manual (data ISO yyyy-MM-dd). Em branco mantém a atual.",
            example = "2027-01-06")
        @Nullable LocalDate proximaRevisao) {}
