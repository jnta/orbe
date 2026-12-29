package dev.jnta.orbe.tasks.adapter.in.dto;

import dev.jnta.orbe.tasks.application.SessaoEmAndamento;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record SessaoFocoResposta(
    UUID id,
    UUID tarefaId,
    String tarefaTitulo,
    String status,
    Instant iniciadaEm,
    @Nullable Instant encerradaEm,
    long duracaoTrabalhadaMs,
    List<IntervaloResposta> intervalos,
    long versao) {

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
