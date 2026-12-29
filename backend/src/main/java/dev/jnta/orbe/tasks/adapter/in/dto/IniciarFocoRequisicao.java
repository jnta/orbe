package dev.jnta.orbe.tasks.adapter.in.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record IniciarFocoRequisicao(
    @NotNull(message = "O id da tarefa é obrigatório.") UUID tarefaId) {}
