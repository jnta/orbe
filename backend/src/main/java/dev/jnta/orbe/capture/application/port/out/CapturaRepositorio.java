package dev.jnta.orbe.capture.application.port.out;

import dev.jnta.orbe.capture.domain.Captura;
import dev.jnta.orbe.capture.domain.ConfirmacaoDeCaptura;
import dev.jnta.orbe.capture.domain.ItemCriado;
import dev.jnta.orbe.capture.domain.ItemDeCaptura;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saída para persistência das tabelas de propriedade do módulo {@code capture}. */
public interface CapturaRepositorio {

  Optional<Captura> buscarPorId(UUID id);

  /** Lê a captura com bloqueio de linha ({@code SELECT ... FOR UPDATE}) na transação atual. */
  Optional<Captura> buscarPorIdParaAtualizar(UUID id);

  /**
   * Adquire o lock transacional de criação de capturas (serializa checagem de idempotência,
   * rascunho aberto e inserção entre requisições concorrentes).
   */
  void bloquearCriacao();

  Optional<Captura> buscarPorChaveIdempotencia(String chaveIdempotencia);

  Optional<Captura> buscarAberta();

  void inserir(Captura captura);

  void atualizar(Captura captura);

  boolean remover(UUID id);

  List<ItemDeCaptura> listarItens(UUID capturaId);

  Optional<ItemDeCaptura> buscarItem(UUID capturaId, UUID itemId);

  void inserirItem(ItemDeCaptura item);

  void atualizarItem(ItemDeCaptura item);

  boolean removerItem(UUID capturaId, UUID itemId);

  void removerItens(UUID capturaId, Collection<UUID> ids);

  Optional<ConfirmacaoDeCaptura> buscarConfirmacao(String chaveIdempotencia);

  void inserirConfirmacao(ConfirmacaoDeCaptura confirmacao);

  List<ItemCriado> listarItensCriados(String chaveConfirmacao);

  void inserirItemCriado(String chaveConfirmacao, ItemCriado item);
}
