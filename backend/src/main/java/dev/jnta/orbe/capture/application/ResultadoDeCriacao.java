package dev.jnta.orbe.capture.application;

import java.util.Objects;

/**
 * Resultado de criar rascunho: `criada=true` para nova captura, `false` para replay idempotente.
 */
public record ResultadoDeCriacao(CapturaDetalhada captura, boolean criada) {

  public ResultadoDeCriacao {
    Objects.requireNonNull(captura, "captura");
  }
}
