package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.application.SessaoEmAndamento;
import org.jspecify.annotations.Nullable;

public record SessaoAtivaResposta(boolean ativa, @Nullable SessaoFocoResposta sessao) {

  public static SessaoAtivaResposta de(SessaoEmAndamento emAndamento) {
    return new SessaoAtivaResposta(true, SessaoFocoResposta.de(emAndamento));
  }

  public static SessaoAtivaResposta vazia() {
    return new SessaoAtivaResposta(false, null);
  }
}
