package dev.jnta.orbe.capture.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Registro idempotente de uma confirmação de captura (parcial ou total). */
public record ConfirmacaoDeCaptura(String chaveIdempotencia, UUID capturaId, Instant criadaEm) {

  public ConfirmacaoDeCaptura {
    chaveIdempotencia = Captura.validarChave(chaveIdempotencia);
    Objects.requireNonNull(capturaId, "capturaId");
    Objects.requireNonNull(criadaEm, "criadaEm");
  }
}
