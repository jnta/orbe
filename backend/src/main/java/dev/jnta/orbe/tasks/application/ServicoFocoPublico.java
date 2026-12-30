package dev.jnta.orbe.tasks.application;

import dev.jnta.orbe.tasks.FocoDeTasks;
import dev.jnta.orbe.tasks.FocoResumo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Implementação interna da API pública de foco de {@code tasks}. */
@Service
public class ServicoFocoPublico implements FocoDeTasks {

  private final ServicoFoco servicoFoco;

  public ServicoFocoPublico(ServicoFoco servicoFoco) {
    this.servicoFoco = servicoFoco;
  }

  @Override
  public FocoResumo iniciar(UUID tarefaId) {
    return converter(servicoFoco.iniciar(tarefaId));
  }

  @Override
  public FocoResumo pausar(UUID sessaoId) {
    return converter(servicoFoco.pausar(sessaoId));
  }

  @Override
  public FocoResumo retomar(UUID sessaoId) {
    return converter(servicoFoco.retomar(sessaoId));
  }

  @Override
  public FocoResumo encerrar(UUID sessaoId) {
    return converter(servicoFoco.encerrar(sessaoId));
  }

  @Override
  public Optional<FocoResumo> ativa() {
    return servicoFoco.ativa().map(ServicoFocoPublico::converter);
  }

  @Override
  public Optional<FocoResumo> buscar(UUID sessaoId) {
    return servicoFoco.buscar(sessaoId).map(ServicoFocoPublico::converter);
  }

  @Override
  public List<FocoResumo> encerradasDaTarefa(UUID tarefaId) {
    return servicoFoco.encerradasDaTarefa(tarefaId).stream()
        .map(ServicoFocoPublico::converter)
        .toList();
  }

  private static FocoResumo converter(SessaoEmAndamento emAndamento) {
    var sessao = emAndamento.sessao();
    return new FocoResumo(
        sessao.id(),
        sessao.tarefaId(),
        emAndamento.tarefaTitulo(),
        sessao.status().valor(),
        sessao.iniciadaEm(),
        sessao.encerradaEm(),
        emAndamento.duracaoTrabalhadaMs(),
        sessao.versao());
  }
}
