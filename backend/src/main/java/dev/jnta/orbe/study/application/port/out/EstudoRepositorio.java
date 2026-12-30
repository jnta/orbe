package dev.jnta.orbe.study.application.port.out;

import dev.jnta.orbe.study.domain.ItemEstudo;
import dev.jnta.orbe.study.domain.SessaoEstudo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para persistência das tabelas de propriedade exclusiva do módulo {@code study}.
 */
public interface EstudoRepositorio {

  /** Serializa operações de fila (criação, reordenação, remoção/restauração). */
  void bloquearFila();

  Optional<ItemEstudo> buscarPorId(UUID id);

  /** Lê o item com bloqueio de linha ({@code SELECT ... FOR UPDATE}) na transação atual. */
  Optional<ItemEstudo> buscarPorIdParaAtualizar(UUID id);

  Optional<ItemEstudo> buscarAtivoPorTarefaId(UUID tarefaId);

  List<ItemEstudo> listarAtivosOrdenados();

  Optional<ItemEstudo> buscarAtivoPorTituloSemelhante(String titulo);

  int proximaPosicao();

  void inserir(ItemEstudo item);

  void atualizar(ItemEstudo item, long versaoEsperada);

  void inserirSessao(SessaoEstudo sessao);

  Optional<SessaoEstudo> buscarSessaoPorFoco(UUID sessaoFocoId);

  List<SessaoEstudo> listarSessoes(UUID itemId);

  void removerSessoes(UUID itemId);
}
