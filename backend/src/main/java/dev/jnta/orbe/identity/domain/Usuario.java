package dev.jnta.orbe.identity.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Usuario(UUID id, String username, String senhaHash, Instant criadoEm) {

  public Usuario {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(username, "username");
    username = username.trim();
    if (username.isEmpty() || username.length() > 120) {
      throw ErroDeDominio.validacao("O nome de usuário deve ter entre 1 e 120 caracteres.");
    }
    Objects.requireNonNull(senhaHash, "senhaHash");
    if (senhaHash.isBlank()) {
      throw ErroDeDominio.validacao("O hash da senha é obrigatório.");
    }
    Objects.requireNonNull(criadoEm, "criadoEm");
  }
}
