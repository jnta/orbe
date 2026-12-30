package dev.jnta.orbe.study.adapter.in.dto;

import dev.jnta.orbe.study.domain.ResumoDeEstudo;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resumo observado de estudo: soma apenas sessões realizadas.")
public record ResumoEstudoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int totalSessoes,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tempo estudado líquido em ms; 0 é observado quando não há sessões.")
        long totalDuracaoMs) {

  public static ResumoEstudoResposta de(ResumoDeEstudo resumo) {
    return new ResumoEstudoResposta(resumo.totalSessoes(), resumo.totalDuracaoMs());
  }
}
