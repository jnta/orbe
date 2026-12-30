package dev.jnta.orbe.tasks.application;

import dev.jnta.orbe.tasks.ComandosDeTasks;
import dev.jnta.orbe.tasks.ConsultasDeTasks;
import dev.jnta.orbe.tasks.FocoDiario;
import dev.jnta.orbe.tasks.TarefaAbertaResumo;
import dev.jnta.orbe.tasks.TarefaDetalhe;
import dev.jnta.orbe.tasks.TarefaResumo;
import dev.jnta.orbe.tasks.application.port.out.SessaoFocoRepositorio;
import dev.jnta.orbe.tasks.application.port.out.TarefaRepositorio;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.Tarefa;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementação interna da API pública de consultas e comandos de {@code tasks}. */
@Service
public class ServicoConsultasDeTasks implements ConsultasDeTasks, ComandosDeTasks {

  private final TarefaRepositorio tarefas;
  private final SessaoFocoRepositorio sessoes;
  private final ServicoTarefas servicoTarefas;
  private final Clock relogio;

  public ServicoConsultasDeTasks(
      TarefaRepositorio tarefas,
      SessaoFocoRepositorio sessoes,
      ServicoTarefas servicoTarefas,
      Clock relogio) {
    this.tarefas = tarefas;
    this.sessoes = sessoes;
    this.servicoTarefas = servicoTarefas;
    this.relogio = relogio;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<TarefaAbertaResumo> proximaTarefaAberta() {
    return tarefas
        .buscarAbertaMaisAntiga()
        .map(tarefa -> new TarefaAbertaResumo(tarefa.id(), tarefa.titulo(), tarefa.criadaEm()));
  }

  @Override
  @Transactional(readOnly = true)
  public List<FocoDiario> focosPorDia(LocalDate inicio, LocalDate fim, ZoneId fuso) {
    Objects.requireNonNull(inicio, "inicio");
    Objects.requireNonNull(fim, "fim");
    Objects.requireNonNull(fuso, "fuso");
    if (fim.isBefore(inicio)) {
      return List.of();
    }
    Instant agora = relogio.instant();
    List<SessaoFoco> todasAsSessoes = sessoes.listarTodas();
    List<FocoDiario> resultado = new ArrayList<>();
    for (LocalDate dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
      Instant inicioDia = dia.atStartOfDay(fuso).toInstant();
      Instant fimDia = dia.plusDays(1).atStartOfDay(fuso).toInstant();
      long duracaoMs = 0;
      for (SessaoFoco sessao : todasAsSessoes) {
        duracaoMs += sessao.duracaoTrabalhadaEntre(inicioDia, fimDia, agora).toMillis();
      }
      if (duracaoMs > 0) {
        resultado.add(new FocoDiario(dia, duracaoMs));
      }
    }
    return List.copyOf(resultado);
  }

  @Override
  @Transactional(readOnly = true)
  public int tarefasConcluidasNoDia(LocalDate dia, ZoneId fuso) {
    Objects.requireNonNull(dia, "dia");
    Objects.requireNonNull(fuso, "fuso");
    Instant inicioDia = dia.atStartOfDay(fuso).toInstant();
    Instant fimDia = dia.plusDays(1).atStartOfDay(fuso).toInstant();
    return tarefas.contarConcluidasEntre(inicioDia, fimDia);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<TarefaResumo> buscarPorTituloSemelhante(String titulo) {
    Objects.requireNonNull(titulo, "titulo");
    if (titulo.trim().isEmpty()) {
      return Optional.empty();
    }
    return tarefas
        .buscarPorTituloIgnorandoCaixa(titulo)
        .map(tarefa -> new TarefaResumo(tarefa.id(), tarefa.titulo()));
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<TarefaDetalhe> buscarTarefa(UUID id) {
    Objects.requireNonNull(id, "id");
    return tarefas
        .buscarPorId(id)
        .map(tarefa -> new TarefaDetalhe(tarefa.id(), tarefa.titulo(), tarefa.status().valor()));
  }

  @Override
  @Transactional
  public TarefaResumo criarTarefa(String titulo) {
    Tarefa tarefa = servicoTarefas.criar(titulo);
    return new TarefaResumo(tarefa.id(), tarefa.titulo());
  }

  @Override
  @Transactional
  public TarefaResumo concluirTarefa(UUID tarefaId) {
    Tarefa tarefa = servicoTarefas.concluir(tarefaId);
    return new TarefaResumo(tarefa.id(), tarefa.titulo());
  }

  @Override
  @Transactional
  public TarefaResumo reabrirTarefa(UUID tarefaId) {
    Tarefa tarefa = servicoTarefas.reabrir(tarefaId);
    return new TarefaResumo(tarefa.id(), tarefa.titulo());
  }
}
