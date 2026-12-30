package dev.jnta.orbe.capture.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Item efetivamente criado no domínio de destino por uma confirmação explícita. */
public record ItemCriado(
    int ordem, TipoItemCaptura tipo, String titulo, UUID referenciaId, Instant criadoEm) {

  public ItemCriado {
    if (ordem < 0) {
      throw new IllegalArgumentException("A ordem do item criado não pode ser negativa.");
    }
    Objects.requireNonNull(tipo, "tipo");
    Objects.requireNonNull(titulo, "titulo");
    Objects.requireNonNull(referenciaId, "referenciaId");
    Objects.requireNonNull(criadoEm, "criadoEm");
  }
}
