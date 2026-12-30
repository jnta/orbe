package dev.jnta.orbe.study.adapter.in.dto;

import dev.jnta.orbe.study.application.EstudoDetalhado;
import dev.jnta.orbe.study.domain.ItemEstudo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(description = "Item da fila de estudos com sessões realizadas e totais observados.")
public record ItemEstudoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Id da tarefa compartilhada em tasks.")
        UUID tarefaId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Duração estimada em minutos, ou null (Sem registro).")
        @Nullable Integer estimativaMinutos,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Referência externa http(s), ou null (Sem registro).")
        @Nullable String referenciaUrl,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Posição na fila (base 0).")
        int posicao,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Estado efetivo do item: na_fila, em_foco ou concluido.",
            allowableValues = {"na_fila", "em_foco", "concluido"})
        String status,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Próxima revisão manual (data local), ou null (Sem registro).")
        @Nullable LocalDate proximaRevisao,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant criadoEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant atualizadoEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long versao,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int totalSessoes,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Soma do tempo líquido das sessões realizadas em ms (0 observado).")
        long totalDuracaoMs,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<SessaoEstudoResposta> sessoes) {

  public static ItemEstudoResposta de(EstudoDetalhado detalhado) {
    ItemEstudo item = detalhado.item();
    return new ItemEstudoResposta(
        item.id(),
        item.tarefaId(),
        item.titulo(),
        item.estimativaMinutos(),
        item.referenciaUrl(),
        item.posicao(),
        detalhado.statusEfetivo().valor(),
        item.proximaRevisao(),
        item.criadoEm(),
        item.atualizadoEm(),
        item.versao(),
        detalhado.totalSessoes(),
        detalhado.totalDuracaoMs(),
        detalhado.sessoes().stream().map(SessaoEstudoResposta::de).toList());
  }
}
