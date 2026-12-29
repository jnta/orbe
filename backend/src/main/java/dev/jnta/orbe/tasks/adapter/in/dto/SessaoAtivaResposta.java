package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.application.SessaoEmAndamento;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

@Schema(description = "Consulta da sessão de foco aberta (ativa ou pausada).")
public record SessaoAtivaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "true se há sessão aberta.")
        boolean ativa,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Sessão aberta; null quando ativa é false.")
        @Nullable SessaoFocoResposta sessao) {

  public static SessaoAtivaResposta de(SessaoEmAndamento emAndamento) {
    return new SessaoAtivaResposta(true, SessaoFocoResposta.de(emAndamento));
  }

  public static SessaoAtivaResposta vazia() {
    return new SessaoAtivaResposta(false, null);
  }
}
