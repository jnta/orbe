package dev.jnta.orbe.study.adapter.in.dto;

import dev.jnta.orbe.study.application.SessaoAtivaDeEstudo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(
    description = "Sessão de foco de um item de estudo (ativa ou pausada), calculada por tasks.")
public record SessaoEstudoEmAndamentoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID itemId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String itemTitulo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID sessaoFocoId,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Estado da sessão de foco: ativa ou pausada.",
            allowableValues = {"ativa", "pausada"})
        String statusSessao,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant iniciadaEm,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tempo trabalhado líquido em ms, pausas descontadas pelo servidor.")
        long duracaoTrabalhadaMs) {

  public static SessaoEstudoEmAndamentoResposta de(SessaoAtivaDeEstudo sessao) {
    return new SessaoEstudoEmAndamentoResposta(
        sessao.itemId(),
        sessao.itemTitulo(),
        sessao.foco().id(),
        sessao.foco().status(),
        sessao.foco().iniciadaEm(),
        sessao.foco().duracaoTrabalhadaMs());
  }
}
