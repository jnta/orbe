package dev.jnta.orbe.today.adapter.in.dto;

import dev.jnta.orbe.today.domain.AgendaDoDia;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    description = "Próximo compromisso do dia (inclui o que está em andamento, com fim informado).")
public record ProximoCompromissoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CompromissoResposta compromisso,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "true quando início <= agora < fim; false para o próximo futuro.")
        boolean emAndamento) {

  public static ProximoCompromissoResposta de(AgendaDoDia.ProximoCompromisso proximoCompromisso) {
    return new ProximoCompromissoResposta(
        CompromissoResposta.de(proximoCompromisso.compromisso()), proximoCompromisso.emAndamento());
  }
}
