package dev.jnta.orbe.study.application;

import dev.jnta.orbe.study.domain.SessaoRealizada;
import java.util.Objects;

/** Resultado idempotente do encerramento de uma sessão de estudo. */
public record SessaoEncerradaDeEstudo(EstudoDetalhado item, SessaoRealizada sessao) {

  public SessaoEncerradaDeEstudo {
    Objects.requireNonNull(item, "item");
    Objects.requireNonNull(sessao, "sessao");
  }
}
