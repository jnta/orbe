package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.application.SessaoEmAndamento;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(description = "Sessão de foco com intervalos e duração trabalhada calculada pelo servidor.")
public record SessaoFocoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID tarefaId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String tarefaTitulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Estado da sessão: ativa, pausada ou encerrada.",
            allowableValues = {"ativa", "pausada", "encerrada"})
        String status,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant iniciadaEm,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Instante de encerramento; null enquanto a sessão está aberta.")
        @Nullable Instant encerradaEm,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "Tempo efetivamente trabalhado em ms, somando apenas intervalos de trabalho.")
        long duracaoTrabalhadaMs,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<IntervaloResposta> intervalos,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long versao) {

  public static SessaoFocoResposta de(SessaoEmAndamento emAndamento) {
    var sessao = emAndamento.sessao();
    return new SessaoFocoResposta(
        sessao.id(),
        sessao.tarefaId(),
        emAndamento.tarefaTitulo(),
        sessao.status().valor(),
        sessao.iniciadaEm(),
        sessao.encerradaEm(),
        emAndamento.duracaoTrabalhadaMs(),
        sessao.intervalos().stream().map(IntervaloResposta::de).toList(),
        sessao.versao());
  }
}
