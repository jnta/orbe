package dev.jnta.orbe.tasks;

import java.util.UUID;

/**
 * API pública de comandos do módulo {@code tasks} para outros módulos (ex.: {@code capture}).
 * Criação passa pelas mesmas regras e transação do serviço interno de tarefas.
 */
public interface ComandosDeTasks {

  /** Cria uma tarefa aberta com o título informado (mesmas regras de {@code Tarefa}). */
  TarefaResumo criarTarefa(String titulo);

  /** Conclui a tarefa (idempotente; exige foco encerrado). */
  TarefaResumo concluirTarefa(UUID tarefaId);

  /** Reabre uma tarefa concluída (idempotente para tarefa já aberta). */
  TarefaResumo reabrirTarefa(UUID tarefaId);
}
