package dev.jnta.orbe.study.application;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.study.ComandosDeEstudos;
import dev.jnta.orbe.study.ConsultasDeEstudos;
import dev.jnta.orbe.study.EstudoResumo;
import dev.jnta.orbe.study.ItemEstudoCriado;
import dev.jnta.orbe.study.NovoItemDeEstudo;
import dev.jnta.orbe.study.application.port.out.EstudoRepositorio;
import dev.jnta.orbe.study.domain.DecisaoConclusao;
import dev.jnta.orbe.study.domain.Dificuldade;
import dev.jnta.orbe.study.domain.DirecaoMovimento;
import dev.jnta.orbe.study.domain.FilaDeEstudos;
import dev.jnta.orbe.study.domain.ItemEstudo;
import dev.jnta.orbe.study.domain.ResumoDeEstudo;
import dev.jnta.orbe.study.domain.SessaoEstudo;
import dev.jnta.orbe.study.domain.SessaoRealizada;
import dev.jnta.orbe.study.domain.StatusItemEstudo;
import dev.jnta.orbe.tasks.ComandosDeTasks;
import dev.jnta.orbe.tasks.ConsultasDeTasks;
import dev.jnta.orbe.tasks.FocoDeTasks;
import dev.jnta.orbe.tasks.FocoResumo;
import dev.jnta.orbe.tasks.TarefaDetalhe;
import dev.jnta.orbe.tasks.TarefaResumo;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso da mesa de estudos. O módulo {@code study} é dono do item, da fila, da próxima
 * revisão e das sessões; o foco/intervalos e a duração trabalhada continuam exclusivamente em
 * {@code tasks}, acessado apenas pela API pública. Nenhum intervalo ou cálculo de tempo é duplicado
 * aqui: a duração registrada é o líquido devolvido por {@link FocoDeTasks}.
 */
@Service
public class ServicoEstudos implements ComandosDeEstudos, ConsultasDeEstudos {

  private final EstudoRepositorio repositorio;
  private final ComandosDeTasks comandosDeTasks;
  private final ConsultasDeTasks consultasDeTasks;
  private final FocoDeTasks focoDeTasks;
  private final Clock relogio;

  public ServicoEstudos(
      EstudoRepositorio repositorio,
      ComandosDeTasks comandosDeTasks,
      ConsultasDeTasks consultasDeTasks,
      FocoDeTasks focoDeTasks,
      Clock relogio) {
    this.repositorio = repositorio;
    this.comandosDeTasks = comandosDeTasks;
    this.consultasDeTasks = consultasDeTasks;
    this.focoDeTasks = focoDeTasks;
    this.relogio = relogio;
  }

  @Override
  @Transactional
  public ItemEstudoCriado criarItem(NovoItemDeEstudo dados) {
    ItemEstudo item = criarInterno(dados);
    return new ItemEstudoCriado(item.id(), item.tarefaId(), item.titulo());
  }

  @Transactional
  public EstudoDetalhado criar(NovoItemDeEstudo dados) {
    ItemEstudo item = criarInterno(dados);
    return detalharComFoco(item, focoDeTasks.ativa().orElse(null));
  }

  private ItemEstudo criarInterno(NovoItemDeEstudo dados) {
    Objects.requireNonNull(dados, "dados");
    String titulo = ItemEstudo.validarTitulo(dados.titulo());
    @Nullable Integer estimativa = ItemEstudo.validarEstimativa(dados.estimativaMinutos());
    @Nullable String referencia = ItemEstudo.normalizarReferencia(dados.referenciaUrl());
    repositorio.bloquearFila();
    int posicao = repositorio.proximaPosicao();
    TarefaResumo tarefa = comandosDeTasks.criarTarefa(titulo);
    Instant agora = relogio.instant();
    ItemEstudo item =
        ItemEstudo.criar(
            UUID.randomUUID(),
            tarefa.id(),
            titulo,
            estimativa,
            referencia,
            dados.proximaRevisao(),
            posicao,
            agora);
    repositorio.inserir(item);
    return item;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<EstudoResumo> buscarPorTituloSemelhante(String titulo) {
    Objects.requireNonNull(titulo, "titulo");
    if (titulo.trim().isEmpty()) {
      return Optional.empty();
    }
    return repositorio
        .buscarAtivoPorTituloSemelhante(titulo)
        .map(item -> new EstudoResumo(item.id(), item.titulo()));
  }

  @Transactional(readOnly = true)
  public LeituraDeEstudos listar() {
    return listarInterno();
  }

  private LeituraDeEstudos listarInterno() {
    @Nullable FocoResumo focoAtivo = focoDeTasks.ativa().orElse(null);
    List<EstudoDetalhado> detalhes =
        repositorio.listarAtivosOrdenados().stream()
            .map(item -> detalharComFoco(item, focoAtivo))
            .toList();
    int totalSessoes = 0;
    long totalDuracaoMs = 0;
    for (EstudoDetalhado detalhe : detalhes) {
      totalSessoes = Math.addExact(totalSessoes, detalhe.totalSessoes());
      totalDuracaoMs = Math.addExact(totalDuracaoMs, detalhe.totalDuracaoMs());
    }
    return new LeituraDeEstudos(detalhes, new ResumoDeEstudo(totalSessoes, totalDuracaoMs));
  }

  @Transactional(readOnly = true)
  public EstudoDetalhado obter(UUID id) {
    ItemEstudo item = carregarAtivo(id);
    return detalharComFoco(item, focoDeTasks.ativa().orElse(null));
  }

  @Transactional
  public LeituraDeEstudos mover(UUID id, DirecaoMovimento direcao) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(direcao, "direcao");
    repositorio.bloquearFila();
    List<ItemEstudo> ativos = repositorio.listarAtivosOrdenados();
    Map<UUID, Long> versoes = new HashMap<>();
    for (ItemEstudo item : ativos) {
      versoes.put(item.id(), item.versao());
    }
    List<ItemEstudo> movidos = FilaDeEstudos.mover(ativos, id, direcao, relogio.instant());
    for (ItemEstudo item : movidos) {
      @Nullable Long versaoOriginal = versoes.get(item.id());
      if (versaoOriginal != null && versaoOriginal.longValue() != item.versao()) {
        repositorio.atualizar(item, versaoOriginal);
      }
    }
    return listarInterno();
  }

  @Transactional
  public void remover(UUID id) {
    repositorio.bloquearFila();
    ItemEstudo item = carregarAtivoParaAtualizar(id);
    @Nullable FocoResumo focoAtivo = focoDeTasks.ativa().orElse(null);
    if (focoAtivo != null && focoAtivo.tarefaId().equals(item.tarefaId())) {
      throw ErroDeDominio.conflito("Encerre a sessão de estudo antes de remover este item.");
    }
    repositorio.atualizar(item.remover(relogio.instant()), item.versao());
    repositorio.removerSessoes(item.id());
  }

  @Transactional
  public EstudoDetalhado restaurar(UUID id) {
    repositorio.bloquearFila();
    ItemEstudo item =
        repositorio
            .buscarPorIdParaAtualizar(id)
            .orElseThrow(() -> ErroDeDominio.naoEncontrado("Item de estudo não encontrado."));
    if (!item.removido()) {
      return detalharComFoco(item, focoDeTasks.ativa().orElse(null));
    }
    if (!sessoesRegistradasDaTarefa(item.tarefaId()).isEmpty()) {
      throw ErroDeDominio.conflito("Itens com sessões registradas não podem ser restaurados.");
    }
    ItemEstudo restaurado = item.restaurar(relogio.instant());
    repositorio.atualizar(restaurado, item.versao());
    return detalharComFoco(restaurado, focoDeTasks.ativa().orElse(null));
  }

  @Transactional
  public EstudoDetalhado concluir(UUID id) {
    ItemEstudo item = carregarAtivoParaAtualizar(id);
    if (item.concluido()) {
      return detalharComFoco(item, focoDeTasks.ativa().orElse(null));
    }
    @Nullable FocoResumo focoAtivo = focoDeTasks.ativa().orElse(null);
    if (focoAtivo != null && focoAtivo.tarefaId().equals(item.tarefaId())) {
      throw ErroDeDominio.conflito("Encerre a sessão de estudo antes de concluir o item.");
    }
    ItemEstudo concluido = item.concluir(relogio.instant());
    repositorio.atualizar(concluido, item.versao());
    comandosDeTasks.concluirTarefa(item.tarefaId());
    return detalharComFoco(concluido, focoDeTasks.ativa().orElse(null));
  }

  @Transactional
  public EstudoDetalhado reabrir(UUID id) {
    ItemEstudo item = carregarAtivoParaAtualizar(id);
    boolean tarefaConcluida = tarefaConcluida(item);
    if (!item.concluido() && !tarefaConcluida) {
      return detalharComFoco(item, focoDeTasks.ativa().orElse(null));
    }
    ItemEstudo base = item;
    if (item.concluido()) {
      base = item.reabrir(relogio.instant());
      repositorio.atualizar(base, item.versao());
    }
    comandosDeTasks.reabrirTarefa(item.tarefaId());
    return detalharComFoco(base, focoDeTasks.ativa().orElse(null));
  }

  @Transactional
  public SessaoAtivaDeEstudo iniciarSessao(UUID itemId) {
    ItemEstudo item = carregarAtivoParaAtualizar(itemId);
    if (item.concluido()) {
      throw ErroDeDominio.conflito(
          "Não é possível iniciar uma sessão em um item concluído. Reabra o item primeiro.");
    }
    if (tarefaConcluida(item)) {
      throw ErroDeDominio.conflito(
          "A tarefa compartilhada está concluída. Reabra o item para iniciar uma sessão.");
    }
    Optional<FocoResumo> aberta = focoDeTasks.ativa();
    if (aberta.isPresent()) {
      FocoResumo foco = aberta.get();
      if (foco.tarefaId().equals(item.tarefaId())) {
        ItemEstudo atualizado = garantirEmFoco(item);
        return new SessaoAtivaDeEstudo(atualizado.id(), atualizado.titulo(), foco);
      }
      Optional<ItemEstudo> outro = repositorio.buscarAtivoPorTarefaId(foco.tarefaId());
      if (outro.isPresent()) {
        throw ErroDeDominio.conflito(
            "Já existe uma sessão de estudo em andamento para “"
                + outro.get().titulo()
                + "”. Encerre-a antes de iniciar outra.");
      }
      throw ErroDeDominio.conflito(
          "Já existe um foco em andamento. Encerre ou continue o foco atual antes de iniciar um"
              + " estudo.");
    }
    FocoResumo foco = focoDeTasks.iniciar(item.tarefaId());
    ItemEstudo emFoco = item.marcarEmFoco(relogio.instant());
    repositorio.atualizar(emFoco, item.versao());
    return new SessaoAtivaDeEstudo(emFoco.id(), emFoco.titulo(), foco);
  }

  @Transactional
  public SessaoAtivaDeEstudo pausarSessao(UUID itemId, UUID sessaoFocoId) {
    ItemEstudo item = carregarAtivoParaAtualizar(itemId);
    FocoResumo foco = carregarFocoDoItem(item, sessaoFocoId);
    if (foco.encerrada()) {
      throw ErroDeDominio.conflito("A sessão de foco já foi encerrada.");
    }
    FocoResumo resultado =
        "pausada".equals(foco.status()) ? foco : focoDeTasks.pausar(sessaoFocoId);
    ItemEstudo atualizado = garantirEmFoco(item);
    return new SessaoAtivaDeEstudo(atualizado.id(), atualizado.titulo(), resultado);
  }

  @Transactional
  public SessaoAtivaDeEstudo retomarSessao(UUID itemId, UUID sessaoFocoId) {
    ItemEstudo item = carregarAtivoParaAtualizar(itemId);
    FocoResumo foco = carregarFocoDoItem(item, sessaoFocoId);
    if (foco.encerrada()) {
      throw ErroDeDominio.conflito("A sessão de foco já foi encerrada.");
    }
    FocoResumo resultado = "ativa".equals(foco.status()) ? foco : focoDeTasks.retomar(sessaoFocoId);
    ItemEstudo atualizado = garantirEmFoco(item);
    return new SessaoAtivaDeEstudo(atualizado.id(), atualizado.titulo(), resultado);
  }

  @Transactional
  public SessaoEncerradaDeEstudo encerrarSessao(
      UUID itemId, UUID sessaoFocoId, RevisaoDeEncerramento revisao) {
    Objects.requireNonNull(revisao, "revisao");
    ItemEstudo item = carregarAtivoParaAtualizar(itemId);
    Optional<SessaoEstudo> existente = repositorio.buscarSessaoPorFoco(sessaoFocoId);
    if (existente.isPresent()) {
      if (!existente.get().itemId().equals(itemId)) {
        throw ErroDeDominio.conflito("A sessão de foco pertence a outro item de estudo.");
      }
      EstudoDetalhado detalhado = detalharComFoco(item, focoDeTasks.ativa().orElse(null));
      SessaoRealizada realizada =
          detalhado.sessoes().stream()
              .filter(sessao -> sessao.sessaoFocoId().equals(sessaoFocoId))
              .findFirst()
              .orElseThrow(() ->
                  ErroDeDominio.conflito(
                      "A sessão de foco registrada não foi encontrada no histórico de foco."));
      return new SessaoEncerradaDeEstudo(detalhado, realizada);
    }
    FocoResumo foco = carregarFocoDoItem(item, sessaoFocoId);
    FocoResumo encerrada = foco.encerrada() ? foco : focoDeTasks.encerrar(sessaoFocoId);
    FilaDeEstudos.validarDuracaoParaEncerramento(encerrada.duracaoTrabalhadaMs());
    Instant agora = relogio.instant();
    DecisaoConclusao decisao = revisao.decisaoConclusao();
    Dificuldade dificuldade = revisao.dificuldade();
    SessaoEstudo sessao =
        new SessaoEstudo(UUID.randomUUID(), itemId, sessaoFocoId, decisao, dificuldade, agora);
    repositorio.inserirSessao(sessao);
    ItemEstudo atualizado = item.registrarEncerramento(agora, decisao, revisao.proximaRevisao());
    repositorio.atualizar(atualizado, item.versao());
    if (decisao == DecisaoConclusao.CONCLUIR) {
      comandosDeTasks.concluirTarefa(item.tarefaId());
    }
    Instant encerradaEm = Objects.requireNonNull(encerrada.encerradaEm());
    SessaoRealizada realizada =
        new SessaoRealizada(
            sessaoFocoId,
            encerrada.iniciadaEm(),
            encerradaEm,
            encerrada.duracaoTrabalhadaMs(),
            decisao,
            dificuldade);
    EstudoDetalhado detalhado = detalharComFoco(atualizado, focoDeTasks.ativa().orElse(null));
    return new SessaoEncerradaDeEstudo(detalhado, realizada);
  }

  private ItemEstudo carregarAtivo(UUID id) {
    Objects.requireNonNull(id, "id");
    return repositorio
        .buscarPorId(id)
        .filter(item -> !item.removido())
        .orElseThrow(() -> ErroDeDominio.naoEncontrado("Item de estudo não encontrado."));
  }

  private ItemEstudo carregarAtivoParaAtualizar(UUID id) {
    Objects.requireNonNull(id, "id");
    return repositorio
        .buscarPorIdParaAtualizar(id)
        .filter(item -> !item.removido())
        .orElseThrow(() -> ErroDeDominio.naoEncontrado("Item de estudo não encontrado."));
  }

  private FocoResumo carregarFocoDoItem(ItemEstudo item, UUID sessaoFocoId) {
    FocoResumo foco =
        focoDeTasks
            .buscar(sessaoFocoId)
            .orElseThrow(() -> ErroDeDominio.naoEncontrado("Sessão de foco não encontrada."));
    if (!foco.tarefaId().equals(item.tarefaId())) {
      throw ErroDeDominio.naoEncontrado("Sessão de foco não encontrada para este item.");
    }
    return foco;
  }

  private ItemEstudo garantirEmFoco(ItemEstudo item) {
    if (item.status() == StatusItemEstudo.EM_FOCO) {
      return item;
    }
    ItemEstudo emFoco = item.marcarEmFoco(relogio.instant());
    repositorio.atualizar(emFoco, item.versao());
    return emFoco;
  }

  private EstudoDetalhado detalharComFoco(ItemEstudo item, @Nullable FocoResumo focoAtivo) {
    Map<UUID, SessaoEstudo> metadados =
        repositorio.listarSessoes(item.id()).stream()
            .collect(
                Collectors.toMap(
                    SessaoEstudo::sessaoFocoId, sessao -> sessao, (primeiro, segundo) -> primeiro));
    List<SessaoRealizada> sessoes = new ArrayList<>();
    for (FocoResumo foco : sessoesRegistradasDaTarefa(item.tarefaId())) {
      Instant encerradaEm = Objects.requireNonNull(foco.encerradaEm());
      @Nullable SessaoEstudo metadado = metadados.get(foco.id());
      DecisaoConclusao decisao =
          metadado == null ? DecisaoConclusao.NAO_INFORMAR : metadado.decisaoConclusao();
      @Nullable Dificuldade dificuldade = metadado == null ? null : metadado.dificuldade();
      sessoes.add(
          new SessaoRealizada(
              foco.id(),
              foco.iniciadaEm(),
              encerradaEm,
              foco.duracaoTrabalhadaMs(),
              decisao,
              dificuldade));
    }
    ResumoDeEstudo resumo = FilaDeEstudos.resumir(sessoes);
    return new EstudoDetalhado(
        item,
        statusEfetivo(item, focoAtivo, tarefaConcluida(item)),
        sessoes,
        resumo.totalSessoes(),
        resumo.totalDuracaoMs());
  }

  private List<FocoResumo> sessoesRegistradasDaTarefa(UUID tarefaId) {
    return focoDeTasks.encerradasDaTarefa(tarefaId).stream()
        .filter(FocoResumo::encerrada)
        .filter(foco -> foco.duracaoTrabalhadaMs() >= FilaDeEstudos.DURACAO_MINIMA_REGISTRO_MS)
        .toList();
  }

  private boolean tarefaConcluida(ItemEstudo item) {
    return consultasDeTasks
        .buscarTarefa(item.tarefaId())
        .map(TarefaDetalhe::concluida)
        .orElse(false);
  }

  private static StatusItemEstudo statusEfetivo(
      ItemEstudo item, @Nullable FocoResumo focoAtivo, boolean tarefaConcluida) {
    if (item.concluido() || tarefaConcluida) {
      return StatusItemEstudo.CONCLUIDO;
    }
    if (focoAtivo != null && focoAtivo.tarefaId().equals(item.tarefaId())) {
      return StatusItemEstudo.EM_FOCO;
    }
    return StatusItemEstudo.NA_FILA;
  }
}
