package dev.jnta.orbe.capture.application;

import dev.jnta.orbe.capture.domain.AvaliacaoDeItem;
import dev.jnta.orbe.capture.domain.Captura;
import dev.jnta.orbe.capture.domain.ItemDeCaptura;
import java.util.List;
import java.util.Objects;

/** Captura com itens e avaliação calculada (status, motivo e erros) para o adapter HTTP. */
public record CapturaDetalhada(Captura captura, List<ItemAvaliado> itens) {

  public CapturaDetalhada {
    Objects.requireNonNull(captura, "captura");
    itens = List.copyOf(itens);
  }

  public record ItemAvaliado(ItemDeCaptura item, AvaliacaoDeItem avaliacao) {

    public ItemAvaliado {
      Objects.requireNonNull(item, "item");
      Objects.requireNonNull(avaliacao, "avaliacao");
    }
  }
}
