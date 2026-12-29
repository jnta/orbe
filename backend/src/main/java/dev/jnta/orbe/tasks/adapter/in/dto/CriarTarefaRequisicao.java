package dev.jnta.orbe.tasks.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para criar uma tarefa aberta.")
public record CriarTarefaRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Título obrigatório, até 200 caracteres.",
            example = "Estudar arquitetura")
        @NotBlank(message = "O título da tarefa é obrigatório.")
        @Size(max = 200, message = "O título da tarefa deve ter no máximo 200 caracteres.")
        String titulo) {}
