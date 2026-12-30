package dev.jnta.orbe.tasks.application;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.application.port.out.SessaoFocoRepositorio;
import dev.jnta.orbe.tasks.application.port.out.TarefaRepositorio;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusTarefa;
import dev.jnta.orbe.tasks.domain.Tarefa;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoTarefas {

  private final TarefaRepositorio tarefas;
  private final SessaoFocoRepositorio sessoes;
  private final Clock relogio;

  public ServicoTarefas(TarefaRepositorio tarefas, SessaoFocoRepositorio sessoes, Clock relogio) {
    this.tarefas = tarefas;
    this.sessoes = sessoes;
    this.relogio = relogio;
  }

  @Transactional
  public Tarefa criar(String titulo) {
    Tarefa tarefa = Tarefa.criar(UUID.randomUUID(), titulo, relogio.instant());
    tarefas.inserir(tarefa);
    return tarefa;
  }

  @Transactional(readOnly = true)
  public List<Tarefa> listar() {
    return tarefas.listar();
  }

  @Transactional(readOnly = true)
  public Tarefa buscar(UUID id) {
    return tarefas
        .buscarPorId(id)
        .orElseThrow(() -> ErroDeDominio.naoEncontrado("Tarefa não encontrada."));
  }

  @Transactional
  public Tarefa reabrir(UUID id) {
    Tarefa tarefa = buscar(id);
    if (tarefa.status() == StatusTarefa.ABERTA) {
      return tarefa;
    }
    Tarefa reaberta = tarefa.reabrir(relogio.instant());
    tarefas.atualizar(reaberta, tarefa.versao());
    return reaberta;
  }

  @Transactional
  public Tarefa concluir(UUID id) {
    Tarefa tarefa = buscar(id);
    if (tarefa.status() == StatusTarefa.CONCLUIDA) {
      return tarefa;
    }
    Optional<SessaoFoco> aberta = sessoes.buscarAberta();
    if (aberta.isPresent() && aberta.get().tarefaId().equals(id)) {
      throw ErroDeDominio.conflito("Encerre a sessão de foco antes de concluir a tarefa.");
    }
    Tarefa concluida = tarefa.concluir(relogio.instant());
    tarefas.atualizar(concluida, tarefa.versao());
    return concluida;
  }
}
