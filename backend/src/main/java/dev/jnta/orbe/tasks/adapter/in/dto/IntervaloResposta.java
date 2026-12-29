package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.domain.IntervaloSessao;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record IntervaloResposta(UUID id, String tipo, Instant inicioEm, @Nullable Instant fimEm) {

  public static IntervaloResposta de(IntervaloSessao intervalo) {
    return new IntervaloResposta(
        intervalo.id(), intervalo.tipo().valor(), intervalo.inicioEm(), intervalo.fimEm());
  }
}
