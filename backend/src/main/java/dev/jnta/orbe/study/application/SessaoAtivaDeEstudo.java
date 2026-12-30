package dev.jnta.orbe.study.application;

import dev.jnta.orbe.tasks.FocoResumo;
import java.util.Objects;
import java.util.UUID;

/** Sessão de foco em andamento ligada a um item de estudo. */
public record SessaoAtivaDeEstudo(UUID itemId, String itemTitulo, FocoResumo foco) {

  public SessaoAtivaDeEstudo {
    Objects.requireNonNull(itemId, "itemId");
    Objects.requireNonNull(itemTitulo, "itemTitulo");
    Objects.requireNonNull(foco, "foco");
  }
}
