package dev.jnta.orbe.identity.adapter.in;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciais do usuário local provisionado.")
public record LoginRequisicao(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Usuário provisionado.")
        @NotBlank(message = "O usuário é obrigatório.")
        String username,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Senha do usuário.")
        @NotBlank(message = "A senha é obrigatória.")
        String password) {}
