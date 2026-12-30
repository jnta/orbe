package dev.jnta.orbe.tasks;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * API pública de consultas do módulo {@code tasks} para outros módulos (ex.: {@code today}). Não
 * expõe repositórios, tabelas ou tipos internos: o chamador só vê os resumos deste pacote base.
 */
public interface ConsultasDeTasks {

  /** Tarefa aberta mais antiga por ordem de criação (desempate por id). */
  Optional<TarefaAbertaResumo> proximaTarefaAberta();

  /**
   * Dias locais com tempo de foco trabalhado (pausas descontadas, intervalos recortados no dia)
   * dentro de [inicio, fim], em ordem crescente de dia. Dias sem trabalho ficam fora da lista; a
   * ausência de sessões em um dia não é confundida com um registro zero.
   */
  List<FocoDiario> focosPorDia(LocalDate inicio, LocalDate fim, ZoneId fuso);

  /** Quantidade de tarefas concluídas cujo instante de conclusão cai no dia local informado. */
  int tarefasConcluidasNoDia(LocalDate dia, ZoneId fuso);

  /**
   * Primeira tarefa (aberta ou concluída) cujo título, normalizado por trim e caixa, é igual ao
   * título informado. Usada para sinalizar potenciais duplicatas sem expor a tabela de tarefas.
   */
  Optional<TarefaResumo> buscarPorTituloSemelhante(String titulo);

  /** Situação atual da tarefa (id, título e status aberta/concluida), se existir. */
  Optional<TarefaDetalhe> buscarTarefa(UUID id);
}
