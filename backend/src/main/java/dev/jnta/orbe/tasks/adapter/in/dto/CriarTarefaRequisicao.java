package dev.jnta.orbe.tasks.adapter.in.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriarTarefaRequisicao(
    @NotBlank(message = "O título da tarefa é obrigatório.")
        @Size(max = 200, message = "O título da tarefa deve ter no máximo 200 caracteres.")
        String titulo) {}
