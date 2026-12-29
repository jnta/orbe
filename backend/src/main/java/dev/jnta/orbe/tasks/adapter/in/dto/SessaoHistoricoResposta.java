package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.application.SessaoHistorico;
import java.time.Instant;
import java.util.UUID;

public record SessaoHistoricoResposta(
    UUID id,
    UUID tarefaId,
    String tarefaTitulo,
    Instant iniciadaEm,
    Instant encerradaEm,
    long duracaoTrabalhadaMs) {

  public static SessaoHistoricoResposta de(SessaoHistorico historico) {
    return new SessaoHistoricoResposta(
        historico.id(),
        historico.tarefaId(),
        historico.tarefaTitulo(),
        historico.iniciadaEm(),
        historico.encerradaEm(),
        historico.duracaoTrabalhadaMs());
  }
}
