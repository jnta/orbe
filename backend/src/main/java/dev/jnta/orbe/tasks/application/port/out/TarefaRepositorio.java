package dev.jnta.orbe.tasks.application.port.out;

import dev.jnta.orbe.tasks.domain.Tarefa;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TarefaRepositorio {

  void inserir(Tarefa tarefa);

  void atualizar(Tarefa tarefa, long versaoEsperada);

  Optional<Tarefa> buscarPorId(UUID id);

  Optional<Tarefa> buscarAbertaMaisAntiga();

  List<Tarefa> listar();

  int contarConcluidasEntre(Instant inicioInclusivo, Instant fimExclusivo);

  Optional<Tarefa> buscarPorTituloIgnorandoCaixa(String titulo);
}
