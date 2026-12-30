package dev.jnta.orbe.tasks.application;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.application.port.out.SessaoFocoRepositorio;
import dev.jnta.orbe.tasks.application.port.out.TarefaRepositorio;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusSessao;
import dev.jnta.orbe.tasks.domain.StatusTarefa;
import dev.jnta.orbe.tasks.domain.Tarefa;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoFoco {

  private final TarefaRepositorio tarefas;
  private final SessaoFocoRepositorio sessoes;
  private final Clock relogio;

  public ServicoFoco(TarefaRepositorio tarefas, SessaoFocoRepositorio sessoes, Clock relogio) {
    this.tarefas = tarefas;
    this.sessoes = sessoes;
    this.relogio = relogio;
  }

  /**
   * Inicia foco para a tarefa. Idempotente quando a sessão aberta já é da mesma tarefa; conflita se
   * houver sessão aberta de outra tarefa ou se a tarefa estiver concluída.
   */
  @Transactional
  public SessaoEmAndamento iniciar(UUID tarefaId) {
    Tarefa tarefa =
        tarefas
            .buscarPorId(tarefaId)
            .orElseThrow(() -> ErroDeDominio.naoEncontrado("Tarefa não encontrada."));
    if (tarefa.status() == StatusTarefa.CONCLUIDA) {
      throw ErroDeDominio.conflito("Não é possível iniciar foco em uma tarefa concluída.");
    }
    Optional<SessaoFoco> aberta = sessoes.buscarAberta();
    if (aberta.isPresent()) {
      SessaoFoco sessao = aberta.get();
      if (sessao.tarefaId().equals(tarefaId)) {
        return emAndamento(sessao, tarefa.titulo());
      }
      throw ErroDeDominio.conflito("Já existe uma sessão de foco em andamento.");
    }
    Instant agora = relogio.instant();
    SessaoFoco nova = SessaoFoco.iniciar(UUID.randomUUID(), tarefaId, agora, UUID.randomUUID());
    sessoes.inserir(nova);
    return emAndamento(nova, tarefa.titulo());
  }

  @Transactional
  public SessaoEmAndamento pausar(UUID sessaoId) {
    SessaoFoco atual = carregar(sessaoId);
    SessaoFoco pausada = atual.pausar(relogio.instant(), UUID.randomUUID());
    sessoes.atualizar(pausada, atual.versao());
    return emAndamento(pausada, tituloDaTarefa(pausada.tarefaId()));
  }

  @Transactional
  public SessaoEmAndamento retomar(UUID sessaoId) {
    SessaoFoco atual = carregar(sessaoId);
    SessaoFoco retomada = atual.retomar(relogio.instant(), UUID.randomUUID());
    sessoes.atualizar(retomada, atual.versao());
    return emAndamento(retomada, tituloDaTarefa(retomada.tarefaId()));
  }

  /** Encerra a sessão (idempotente); a tarefa permanece como estava. */
  @Transactional
  public SessaoEmAndamento encerrar(UUID sessaoId) {
    SessaoFoco atual = carregar(sessaoId);
    if (atual.status() == StatusSessao.ENCERRADA) {
      return emAndamento(atual, tituloDaTarefa(atual.tarefaId()));
    }
    SessaoFoco encerrada = atual.encerrar(relogio.instant());
    sessoes.atualizar(encerrada, atual.versao());
    return emAndamento(encerrada, tituloDaTarefa(encerrada.tarefaId()));
  }

  @Transactional(readOnly = true)
  public Optional<SessaoEmAndamento> ativa() {
    return sessoes
        .buscarAberta()
        .map(sessao -> emAndamento(sessao, tituloDaTarefa(sessao.tarefaId())));
  }

  @Transactional(readOnly = true)
  public Optional<SessaoEmAndamento> buscar(UUID sessaoId) {
    return sessoes
        .buscarPorId(sessaoId)
        .map(sessao -> emAndamento(sessao, tituloDaTarefa(sessao.tarefaId())));
  }

  @Transactional(readOnly = true)
  public List<SessaoEmAndamento> encerradasDaTarefa(UUID tarefaId) {
    String titulo = tituloDaTarefa(tarefaId);
    return sessoes.listarEncerradasPorTarefa(tarefaId).stream()
        .map(sessao -> emAndamento(sessao, titulo))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<SessaoHistorico> historico() {
    Map<UUID, String> titulos =
        tarefas.listar().stream()
            .collect(
                Collectors.toMap(
                    Tarefa::id,
                    Tarefa::titulo,
                    (primeiro, segundo) -> primeiro,
                    java.util.HashMap::new));
    Instant agora = relogio.instant();
    return sessoes.listarEncerradas().stream()
        .map(sessao ->
            new SessaoHistorico(
                sessao.id(),
                sessao.tarefaId(),
                titulos.getOrDefault(sessao.tarefaId(), "Tarefa removida"),
                sessao.iniciadaEm(),
                Objects.requireNonNull(sessao.encerradaEm()),
                sessao.duracaoTrabalhada(agora).toMillis()))
        .toList();
  }

  private SessaoFoco carregar(UUID sessaoId) {
    return sessoes
        .buscarPorId(sessaoId)
        .orElseThrow(() -> ErroDeDominio.naoEncontrado("Sessão de foco não encontrada."));
  }

  private String tituloDaTarefa(UUID tarefaId) {
    return tarefas.buscarPorId(tarefaId).map(Tarefa::titulo).orElse("Tarefa removida");
  }

  private SessaoEmAndamento emAndamento(SessaoFoco sessao, String tarefaTitulo) {
    return new SessaoEmAndamento(
        sessao, tarefaTitulo, sessao.duracaoTrabalhada(relogio.instant()).toMillis());
  }
}
