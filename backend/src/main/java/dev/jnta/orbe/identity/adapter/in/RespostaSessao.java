package dev.jnta.orbe.identity.adapter.in;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(description = "Estado da sessão autenticada do usuário local.")
public record RespostaSessao(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "true quando há sessão autenticada.")
        boolean autenticado,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Nome do usuário autenticado; null quando autenticado é false.")
        @Nullable String usuario) {}
