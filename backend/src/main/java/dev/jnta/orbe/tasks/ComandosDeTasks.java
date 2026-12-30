package dev.jnta.orbe.tasks;

/**
 * API pública de comandos do módulo {@code tasks} para outros módulos (ex.: {@code capture}).
 * Criação passa pelas mesmas regras e transação do serviço interno de tarefas.
 */
public interface ComandosDeTasks {

  /** Cria uma tarefa aberta com o título informado (mesmas regras de {@code Tarefa}). */
  TarefaResumo criarTarefa(String titulo);
}
