package dev.jnta.orbe.study;

/** API pública de comandos do módulo {@code study} para outros módulos (ex.: {@code capture}). */
public interface ComandosDeEstudos {

  /** Cria o item de estudo e a tarefa compartilhada associada na mesma transação. */
  ItemEstudoCriado criarItem(NovoItemDeEstudo dados);
}
