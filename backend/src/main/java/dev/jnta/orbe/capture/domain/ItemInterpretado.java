package dev.jnta.orbe.capture.domain;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Saída pura da interpretação de um trecho do texto de captura. */
public record ItemInterpretado(
    String trecho,
    TipoItemCaptura tipo,
    String titulo,
    @Nullable Integer estimativaMinutos,
    boolean origemAmbigua) {

  public ItemInterpretado {
    Objects.requireNonNull(trecho, "trecho");
    Objects.requireNonNull(tipo, "tipo");
    Objects.requireNonNull(titulo, "titulo");
  }
}
