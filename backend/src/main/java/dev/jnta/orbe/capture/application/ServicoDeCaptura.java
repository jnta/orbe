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
import dev.jnta.orbe.study.ComandosDeEstudos;
import dev.jnta.orbe.study.ConsultasDeEstudos;
import dev.jnta.orbe.study.EstudoResumo;
import dev.jnta.orbe.study.ItemEstudoCriado;
import dev.jnta.orbe.study.NovoItemDeEstudo;
import dev.jnta.orbe.tasks.ComandosDeTasks;
import dev.jnta.orbe.tasks.ConsultasDeTasks;
import dev.jnta.orbe.tasks.TarefaResumo;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Casos de uso da Captura textual global: rascunho persistido, revisão de itens, confirmação
 * explícita e idempotente e descarte. Só acessa {@code tasks} e {@code study} pela API pública dos
 * pacotes base.
 *
 * <p>Concorrência: criação e confirmação rodam em {@link TransactionTemplate} para que colisões de
 * chave única/índice de rascunho aberto sejam tratadas fora da transação abortada (reconsulta por
 * chave e replay/409). Mutações por captura travam a linha da captura ({@code SELECT ... FOR
 * UPDATE}), serializando confirmações e edições concorrentes da mesma captura.
 */
@Service
public class ServicoDeCaptura {

  private final CapturaRepositorio repositorio;
  private final InterpretadorDeCaptura interpretador;
  private final ConsultasDeTasks consultasDeTasks;
  private final ComandosDeTasks comandosDeTasks;
  private final ConsultasDeEstudos consultasDeEstudos;
  private final ComandosDeEstudos comandosDeEstudos;
  private final Clock relogio;
  private final TransactionTemplate transacao;

  public ServicoDeCaptura(
      CapturaRepositorio repositorio,
      InterpretadorDeCaptura interpretador,
      ConsultasDeTasks consultasDeTasks,
      ComandosDeTasks comandosDeTasks,
      ConsultasDeEstudos consultasDeEstudos,
      ComandosDeEstudos comandosDeEstudos,
      Clock relogio,
      PlatformTransactionManager gerenciadorTransacoes) {
    this.repositorio = repositorio;
    this.interpretador = interpretador;
    this.consultasDeTasks = consultasDeTasks;
    this.comandosDeTasks = comandosDeTasks;
    this.consultasDeEstudos = consultasDeEstudos;
    this.comandosDeEstudos = comandosDeEstudos;
    this.relogio = relogio;
    this.transacao = new TransactionTemplate(gerenciadorTransacoes);
  }

  public ResultadoDeCriacao criarRascunho(String texto, String chaveIdempotencia) {
    Captura.validarTexto(texto);
    String chave = Captura.validarChave(chaveIdempotencia);
    try {
      return Objects.requireNonNull(
          transacao.execute(status -> criarRascunhoEmTransacao(texto, chave)));
    } catch (DataIntegrityViolationException erro) {
      return resolverColisaoDeCriacao(texto, chave);
    }
  }

  private ResultadoDeCriacao criarRascunhoEmTransacao(String texto, String chave) {
    repositorio.bloquearCriacao();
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
    repositorio.inserir(captura);
    int ordem = 0;
    for (ItemInterpretado interpretado : interpretados) {
      ItemDeCaptura item =
          ItemDeCaptura.criar(UUID.randomUUID(), captura.id(), ordem++, interpretado, agora);
      repositorio.inserirItem(item);
    }
    return new ResultadoDeCriacao(detalhar(captura), true);
  }

  private ResultadoDeCriacao resolverColisaoDeCriacao(String texto, String chave) {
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
    throw ErroDeDominio.conflito(
        "Não foi possível criar o rascunho de captura por uma alteração concorrente. Tente"
            + " novamente.");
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

  public ResultadoDeConfirmacao confirmar(UUID capturaId, String chaveConfirmacao) {
    String chave = Captura.validarChave(chaveConfirmacao);
    try {
      return Objects.requireNonNull(
          transacao.execute(status -> confirmarEmTransacao(capturaId, chave)));
    } catch (DataIntegrityViolationException erro) {
      return resolverColisaoDeConfirmacao(capturaId, chave);
    }
  }

  private ResultadoDeConfirmacao confirmarEmTransacao(UUID capturaId, String chave) {
    Optional<Captura> possivel = repositorio.buscarPorIdParaAtualizar(capturaId);
    if (possivel.isEmpty()) {
      if (repositorio.buscarConfirmacao(chave).isPresent()) {
        throw ErroDeDominio.conflito("A chave de confirmação já foi utilizada em outra captura.");
      }
      throw ErroDeDominio.naoEncontrado("Captura não encontrada.");
    }
    Captura captura = possivel.get();
    Optional<ConfirmacaoDeCaptura> existente = repositorio.buscarConfirmacao(chave);
    if (existente.isPresent()) {
      ConfirmacaoDeCaptura confirmacao = existente.get();
      if (!confirmacao.capturaId().equals(capturaId)) {
        throw ErroDeDominio.conflito("A chave de confirmação já foi utilizada em outra captura.");
      }
      return montarReplay(capturaId, chave, captura);
    }
    if (!captura.aberta()) {
      throw ErroDeDominio.conflito("A captura já foi confirmada e não pode ser editada.");
    }
    CapturaDetalhada detalhada = detalhar(captura);
    List<ItemDeCaptura> prontosParaCriar =
        detalhada.itens().stream()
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
      ItemCriado itemCriado;
      if (item.tipo() == TipoItemCaptura.ESTUDO) {
        ItemEstudoCriado criado =
            comandosDeEstudos.criarItem(
                new NovoItemDeEstudo(
                    item.tituloLimpo(), item.estimativaMinutos(), item.referenciaUrl(), null));
        itemCriado =
            new ItemCriado(
                ordemCriado++, TipoItemCaptura.ESTUDO, criado.titulo(), criado.id(), agora);
      } else {
        TarefaResumo criada = comandosDeTasks.criarTarefa(item.tituloLimpo());
        itemCriado =
            new ItemCriado(
                ordemCriado++, TipoItemCaptura.TAREFA, criada.titulo(), criada.id(), agora);
      }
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

  private ResultadoDeConfirmacao resolverColisaoDeConfirmacao(UUID capturaId, String chave) {
    Optional<ConfirmacaoDeCaptura> confirmacao = repositorio.buscarConfirmacao(chave);
    if (confirmacao.isPresent()) {
      if (!confirmacao.get().capturaId().equals(capturaId)) {
        throw ErroDeDominio.conflito("A chave de confirmação já foi utilizada em outra captura.");
      }
      Optional<Captura> atual = repositorio.buscarPorId(capturaId);
      if (atual.isPresent()) {
        return montarReplay(capturaId, chave, atual.get());
      }
    }
    Optional<Captura> atual = repositorio.buscarPorId(capturaId);
    if (atual.isEmpty()) {
      throw ErroDeDominio.naoEncontrado("Captura não encontrada.");
    }
    if (!atual.get().aberta()) {
      throw ErroDeDominio.conflito("A captura já foi confirmada e não pode ser editada.");
    }
    throw ErroDeDominio.conflito(
        "A captura foi alterada por outra operação. Recarregue e tente novamente.");
  }

  private ResultadoDeConfirmacao montarReplay(UUID capturaId, String chave, Captura capturaAtual) {
    List<ItemCriado> criados = repositorio.listarItensCriados(chave);
    @Nullable CapturaDetalhada restante = capturaAtual.aberta() ? detalhar(capturaAtual) : null;
    return new ResultadoDeConfirmacao(capturaId, chave, criados, restante);
  }

  @Transactional
  public void descartar(UUID capturaId) {
    Captura captura =
        repositorio
            .buscarPorIdParaAtualizar(capturaId)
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
            .buscarPorIdParaAtualizar(capturaId)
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
    List<String> titulosEstudosExistentes = new ArrayList<>();
    for (ItemDeCaptura item : itens) {
      if (!item.tituloLimpo().isEmpty()) {
        consultasDeTasks
            .buscarPorTituloSemelhante(item.tituloLimpo())
            .map(TarefaResumo::titulo)
            .ifPresent(titulosTarefasExistentes::add);
        consultasDeEstudos
            .buscarPorTituloSemelhante(item.tituloLimpo())
            .map(EstudoResumo::titulo)
            .ifPresent(titulosEstudosExistentes::add);
      }
    }
    List<CapturaDetalhada.ItemAvaliado> avaliados = new ArrayList<>();
    for (ItemDeCaptura item : itens) {
      AvaliacaoDeItem avaliacao =
          AvaliadorDeItens.avaliar(item, itens, titulosTarefasExistentes, titulosEstudosExistentes);
      avaliados.add(new CapturaDetalhada.ItemAvaliado(item, avaliacao));
    }
    return new CapturaDetalhada(captura, avaliados);
  }
}
