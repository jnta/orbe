package dev.jnta.orbe.capture.application;

import dev.jnta.orbe.capture.domain.ItemCriado;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Resultado de confirmar itens prontos; `capturaRestante` é nula quando o rascunho terminou. */
public record ResultadoDeConfirmacao(
    UUID capturaId,
    String chaveIdempotencia,
    List<ItemCriado> itensCriados,
    @Nullable CapturaDetalhada capturaRestante) {

  public ResultadoDeConfirmacao {
    Objects.requireNonNull(capturaId, "capturaId");
    Objects.requireNonNull(chaveIdempotencia, "chaveIdempotencia");
    itensCriados = List.copyOf(itensCriados);
  }
}
