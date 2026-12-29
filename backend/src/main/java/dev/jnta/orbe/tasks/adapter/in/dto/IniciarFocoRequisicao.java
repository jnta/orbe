package dev.jnta.orbe.tasks.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Schema(description = "Dados para iniciar uma sessão de foco.")
public record IniciarFocoRequisicao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Id da tarefa aberta em que o foco será iniciado.")
        @NotNull(message = "O id da tarefa é obrigatório.")
        UUID tarefaId) {}
