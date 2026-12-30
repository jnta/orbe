package dev.jnta.orbe.study.adapter.in.dto;

import dev.jnta.orbe.study.application.SessaoEncerradaDeEstudo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado idempotente do encerramento de uma sessão de estudo.")
public record SessaoEstudoEncerradaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ItemEstudoResposta item,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) SessaoEstudoResposta sessao) {

  public static SessaoEstudoEncerradaResposta de(SessaoEncerradaDeEstudo resultado) {
    return new SessaoEstudoEncerradaResposta(
        ItemEstudoResposta.de(resultado.item()), SessaoEstudoResposta.de(resultado.sessao()));
  }
}
