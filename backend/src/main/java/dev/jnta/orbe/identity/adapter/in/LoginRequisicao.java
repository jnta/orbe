package dev.jnta.orbe.identity.adapter.in;

import jakarta.validation.constraints.NotBlank;

public record LoginRequisicao(
    @NotBlank(message = "O usuário é obrigatório.") String username,
    @NotBlank(message = "A senha é obrigatória.") String password) {}
