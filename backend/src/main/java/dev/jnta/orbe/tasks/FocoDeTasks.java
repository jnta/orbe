package dev.jnta.orbe.tasks;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * API pública de foco de {@code tasks} para outros módulos (ex.: {@code study}). Toda duração é
 * calculada aqui a partir dos intervalos persistidos; o chamador só recebe o resultado.
 */
public interface FocoDeTasks {

  /** Inicia foco na tarefa; idempotente se a sessão aberta já é da mesma tarefa. */
  FocoResumo iniciar(UUID tarefaId);

  FocoResumo pausar(UUID sessaoId);

  FocoResumo retomar(UUID sessaoId);

  /** Encerra a sessão (idempotente); não altera o status da tarefa. */
  FocoResumo encerrar(UUID sessaoId);

  /** Sessão aberta (ativa ou pausada), se houver. */
  Optional<FocoResumo> ativa();

  Optional<FocoResumo> buscar(UUID sessaoId);

  /** Sessões encerradas da tarefa, em ordem cronológica de encerramento. */
  List<FocoResumo> encerradasDaTarefa(UUID tarefaId);
}
