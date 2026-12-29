package dev.jnta.orbe.identity.adapter.in;

import org.jspecify.annotations.Nullable;

public record RespostaSessao(boolean autenticado, @Nullable String usuario) {}
