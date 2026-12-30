package dev.jnta.orbe.study.adapter.in.dto;

import dev.jnta.orbe.study.domain.SessaoRealizada;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(
    description =
        "Sessão de estudo realizada. Horários e duração líquida vêm do servidor de foco (tasks).")
public record SessaoEstudoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID sessaoFocoId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant iniciadaEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant encerradaEm,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tempo trabalhado líquido em ms, pausas descontadas pelo servidor.")
        long duracaoTrabalhadaMs,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Resposta registrada a “A tarefa terminou?”.",
            allowableValues = {"nao_informar", "concluir", "continua"})
        String decisaoConclusao,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Dificuldade percebida registrada, ou null.",
            allowableValues = {"tranquila", "alguma_dificuldade", "dificil"})
        @Nullable String dificuldade) {

  public static SessaoEstudoResposta de(SessaoRealizada sessao) {
    return new SessaoEstudoResposta(
        sessao.sessaoFocoId(),
        sessao.iniciadaEm(),
        sessao.encerradaEm(),
        sessao.duracaoTrabalhadaMs(),
        sessao.decisaoConclusao().valor(),
        sessao.dificuldade() == null ? null : sessao.dificuldade().valor());
  }
}
