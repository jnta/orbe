package dev.jnta.orbe.capture.application;

import dev.jnta.orbe.capture.application.port.out.CapturaRepositorio;
import dev.jnta.orbe.capture.application.port.out.InterpretadorDeCaptura;
import dev.jnta.orbe.capture.domain.AvaliacaoDeItem;
import dev.jnta.orbe.capture.domain.AvaliadorDeItens;
import dev.jnta.orbe.capture.domain.Captura;
import dev.jnta.orbe.capture.domain.ConfirmacaoDeCaptura;
import dev.jnta.orbe.capture.domain.ItemCriado;
import dev.jnta.orbe.capture.domain.ItemDeCaptura;
import dev.jnta.orbe.capture.domain.ItemInterpretado;
import dev.jnta.orbe.capture.domain.TipoItemCaptura;
import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.ComandosDeTasks;
import dev.jnta.orbe.tasks.ConsultasDeTasks;
import dev.jnta.orbe.tasks.TarefaResumo;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso da Captura textual global: rascunho persistido, revisão de itens, confirmação
 * explícita e idempotente e descarte. Só acessa {@code tasks} pela API pública do pacote base.
 */
@Service
public class ServicoDeCaptura {

  private final CapturaRepositorio repositorio;
  private final InterpretadorDeCaptura interpretador;
  private final ConsultasDeTasks consultasDeTasks;
  private final ComandosDeTasks comandosDeTasks;
  private final Clock relogio;

  public ServicoDeCaptura(
      CapturaRepositorio repositorio,
      InterpretadorDeCaptura interpretador,
      ConsultasDeTasks consultasDeTasks,
      ComandosDeTasks comandosDeTasks,
      Clock relogio) {
    this.repositorio = repositorio;
    this.interpretador = interpretador;
    this.consultasDeTasks = consultasDeTasks;
    this.comandosDeTasks = comandosDeTasks;
    this.relogio = relogio;
  }

  @Transactional
  public ResultadoDeCriacao criarRascunho(String texto, String chaveIdempotencia) {
    Captura.validarTexto(texto);
    String chave = Captura.validarChave(chaveIdempotencia);
    Optional<Captura> existente = repositorio.buscarPorChaveIdempotencia(chave);
    if (existente.isPresent()) {
      Captura captura = existente.get();
      if (!captura.textoOriginal().equals(texto)) {
        throw ErroDeDominio.conflito(
            "A chave de idempotência já foi usada com outro texto de captura.");
      }
      return new ResultadoDeCriacao(detalhar(captura), false);
    }
    if (repositorio.buscarAberta().isPresent()) {
      throw ErroDeDominio.conflito(
          "Já existe um rascunho de captura aberto. Continue ou descarte o rascunho atual.");
    }
    List<ItemInterpretado> interpretados = interpretador.interpretar(texto);
    if (interpretados.isEmpty()) {
      throw ErroDeDominio.validacao(
          "Não encontramos itens nessa frase. Edite o texto ou descarte.");
    }
    Instant agora = relogio.instant();
    Captura captura = Captura.criar(UUID.randomUUID(), chave, texto, agora);
    try {
      repositorio.inserir(captura);
    } catch (DataIntegrityViolationException erro) {
      throw ErroDeDominio.conflito(
          "Já existe um rascunho de captura aberto ou a chave de idempotência já foi usada.");
    }
    int ordem = 0;
    for (ItemInterpretado interpretado : interpretados) {
      ItemDeCaptura item =
          ItemDeCaptura.criar(UUID.randomUUID(), captura.id(), ordem++, interpretado, agora);
      repositorio.inserirItem(item);
    }
    return new ResultadoDeCriacao(detalhar(captura), true);
  }

  @Transactional(readOnly = true)
  public Optional<CapturaDetalhada> rascunho() {
    return repositorio.buscarAberta().map(this::detalhar);
  }

  @Transactional
  public CapturaDetalhada editarItem(
      UUID capturaId,
      UUID itemId,
      String titulo,
      TipoItemCaptura tipo,
      @Nullable Integer estimativaMinutos,
      @Nullable String referenciaUrl) {
    Captura captura = carregarAberta(capturaId);
    ItemDeCaptura item = carregarItem(capturaId, itemId);
    Instant agora = relogio.instant();
    ItemDeCaptura editado = item.editar(titulo, tipo, estimativaMinutos, referenciaUrl, agora);
    repositorio.atualizarItem(editado);
    captura = captura.atualizadaEm(agora);
    repositorio.atualizar(captura);
    return detalhar(captura);
  }

  @Transactional
  public CapturaDetalhada manterComoNovo(UUID capturaId, UUID itemId) {
    Captura captura = carregarAberta(capturaId);
    ItemDeCaptura item = carregarItem(capturaId, itemId);
    Instant agora = relogio.instant();
    repositorio.atualizarItem(item.manterComoNovo(agora));
    captura = captura.atualizadaEm(agora);
    repositorio.atualizar(captura);
    return detalhar(captura);
  }

  @Transactional
  public CapturaDetalhada confirmarInterpretacao(UUID capturaId, UUID itemId) {
    Captura captura = carregarAberta(capturaId);
    ItemDeCaptura item = carregarItem(capturaId, itemId);
    Instant agora = relogio.instant();
    repositorio.atualizarItem(item.confirmarInterpretacao(agora));
    captura = captura.atualizadaEm(agora);
    repositorio.atualizar(captura);
    return detalhar(captura);
  }

  @Transactional
  public CapturaDetalhada descartarItem(UUID capturaId, UUID itemId) {
    Captura captura = carregarAberta(capturaId);
    if (!repositorio.removerItem(capturaId, itemId)) {
      throw ErroDeDominio.naoEncontrado("Item de captura não encontrado.");
    }
    Instant agora = relogio.instant();
    captura = captura.atualizadaEm(agora);
    repositorio.atualizar(captura);
    return detalhar(captura);
  }

  @Transactional
  public ResultadoDeConfirmacao confirmar(UUID capturaId, String chaveConfirmacao) {
    String chave = Captura.validarChave(chaveConfirmacao);
    Optional<ConfirmacaoDeCaptura> existente = repositorio.buscarConfirmacao(chave);
    if (existente.isPresent()) {
      ConfirmacaoDeCaptura confirmacao = existente.get();
      if (!confirmacao.capturaId().equals(capturaId)) {
        throw ErroDeDominio.conflito("A chave de confirmação já foi utilizada em outra captura.");
      }
      List<ItemCriado> criados = repositorio.listarItensCriados(chave);
      Optional<Captura> capturaAtual = repositorio.buscarPorId(capturaId);
      @Nullable CapturaDetalhada restante =
          capturaAtual.filter(Captura::aberta).map(this::detalhar).orElse(null);
      return new ResultadoDeConfirmacao(capturaId, chave, criados, restante);
    }
    Captura captura = carregarAberta(capturaId);
    CapturaDetalhada detalhada = detalhar(captura);
    List<ItemDeCaptura> prontosParaCriar =
        detalhada.itens().stream()
            .filter(item -> item.item().tipo() == TipoItemCaptura.TAREFA)
            .filter(item -> item.avaliacao().pronto())
            .map(CapturaDetalhada.ItemAvaliado::item)
            .sorted(Comparator.comparingInt(ItemDeCaptura::ordem))
            .toList();
    if (prontosParaCriar.isEmpty()) {
      throw ErroDeDominio.conflito("Não há itens prontos para confirmar.");
    }
    Instant agora = relogio.instant();
    ConfirmacaoDeCaptura confirmacao = new ConfirmacaoDeCaptura(chave, capturaId, agora);
    repositorio.inserirConfirmacao(confirmacao);
    List<ItemCriado> criados = new ArrayList<>();
    int ordemCriado = 0;
    for (ItemDeCaptura item : prontosParaCriar) {
      TarefaResumo criada = comandosDeTasks.criarTarefa(item.tituloLimpo());
      ItemCriado itemCriado =
          new ItemCriado(
              ordemCriado++, TipoItemCaptura.TAREFA, criada.titulo(), criada.id(), agora);
      repositorio.inserirItemCriado(chave, itemCriado);
      criados.add(itemCriado);
    }
    repositorio.removerItens(capturaId, prontosParaCriar.stream().map(ItemDeCaptura::id).toList());
    List<ItemDeCaptura> restantes = repositorio.listarItens(capturaId);
    Captura atualizada =
        restantes.isEmpty() ? captura.confirmadaEm(agora) : captura.atualizadaEm(agora);
    repositorio.atualizar(atualizada);
    @Nullable CapturaDetalhada capturaRestante =
        atualizada.aberta() ? detalharComItens(atualizada, restantes) : null;
    return new ResultadoDeConfirmacao(capturaId, chave, criados, capturaRestante);
  }

  @Transactional
  public void descartar(UUID capturaId) {
    Captura captura =
        repositorio
            .buscarPorId(capturaId)
            .orElseThrow(() -> ErroDeDominio.naoEncontrado("Captura não encontrada."));
    if (!captura.aberta()) {
      throw ErroDeDominio.conflito("Apenas rascunhos abertos podem ser descartados.");
    }
    if (!repositorio.remover(capturaId)) {
      throw ErroDeDominio.naoEncontrado("Captura não encontrada.");
    }
  }

  private Captura carregarAberta(UUID capturaId) {
    Captura captura =
        repositorio
            .buscarPorId(capturaId)
            .orElseThrow(() -> ErroDeDominio.naoEncontrado("Captura não encontrada."));
    if (!captura.aberta()) {
      throw ErroDeDominio.conflito("A captura já foi confirmada e não pode ser editada.");
    }
    return captura;
  }

  private ItemDeCaptura carregarItem(UUID capturaId, UUID itemId) {
    return repositorio
        .buscarItem(capturaId, itemId)
        .orElseThrow(() -> ErroDeDominio.naoEncontrado("Item de captura não encontrado."));
  }

  private CapturaDetalhada detalhar(Captura captura) {
    return detalharComItens(captura, repositorio.listarItens(captura.id()));
  }

  private CapturaDetalhada detalharComItens(Captura captura, List<ItemDeCaptura> itens) {
    List<String> titulosTarefasExistentes = new ArrayList<>();
    for (ItemDeCaptura item : itens) {
      if (!item.tituloLimpo().isEmpty()) {
        consultasDeTasks
            .buscarPorTituloSemelhante(item.tituloLimpo())
            .map(TarefaResumo::titulo)
            .ifPresent(titulosTarefasExistentes::add);
      }
    }
    List<CapturaDetalhada.ItemAvaliado> avaliados = new ArrayList<>();
    for (ItemDeCaptura item : itens) {
      AvaliacaoDeItem avaliacao = AvaliadorDeItens.avaliar(item, itens, titulosTarefasExistentes);
      avaliados.add(new CapturaDetalhada.ItemAvaliado(item, avaliacao));
    }
    return new CapturaDetalhada(captura, avaliados);
  }
}
