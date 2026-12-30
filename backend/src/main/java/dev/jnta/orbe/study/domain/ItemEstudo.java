package dev.jnta.orbe.study.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Item da fila de estudos. Pertence ao módulo {@code study}, que é dono do título, estimativa,
 * referência, posição, status, próxima revisão e sessões; a tarefa compartilhada em {@code tasks} é
 * referenciada apenas por {@link #tarefaId()}.
 */
public record ItemEstudo(
    UUID id,
    UUID tarefaId,
    String titulo,
    @Nullable Integer estimativaMinutos,
    @Nullable String referenciaUrl,
    int posicao,
    StatusItemEstudo status,
    @Nullable LocalDate proximaRevisao,
    Instant criadoEm,
    Instant atualizadoEm,
    long versao,
    @Nullable Instant removidoEm) {

  public static final int TITULO_MAXIMO = 200;
  public static final int ESTIMATIVA_MINIMA = 1;
  public static final int ESTIMATIVA_MAXIMA = 1440;
  public static final int URL_MAXIMA = 2000;

  public ItemEstudo {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(tarefaId, "tarefaId");
    titulo = validarTitulo(titulo);
    estimativaMinutos = validarEstimativa(estimativaMinutos);
    referenciaUrl = normalizarReferencia(referenciaUrl);
    if (posicao < 0) {
      throw ErroDeDominio.validacao("A posição na fila não pode ser negativa.");
    }
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(criadoEm, "criadoEm");
    Objects.requireNonNull(atualizadoEm, "atualizadoEm");
    if (versao < 0) {
      throw ErroDeDominio.validacao("A versão do item de estudo não pode ser negativa.");
    }
  }

  public static String validarTitulo(String titulo) {
    Objects.requireNonNull(titulo, "titulo");
    String limpo = titulo.trim();
    if (limpo.isEmpty()) {
      throw ErroDeDominio.validacao("O título do item de estudo é obrigatório.");
    }
    if (limpo.length() > TITULO_MAXIMO) {
      throw ErroDeDominio.validacao(
          "O título do item de estudo deve ter no máximo " + TITULO_MAXIMO + " caracteres.");
    }
    return limpo;
  }

  public static @Nullable Integer validarEstimativa(@Nullable Integer estimativaMinutos) {
    if (estimativaMinutos == null) {
      return null;
    }
    if (estimativaMinutos < ESTIMATIVA_MINIMA || estimativaMinutos > ESTIMATIVA_MAXIMA) {
      throw ErroDeDominio.validacao(
          "Informe uma duração inteira em minutos entre "
              + ESTIMATIVA_MINIMA
              + " e "
              + ESTIMATIVA_MAXIMA
              + ".");
    }
    return estimativaMinutos;
  }

  public static @Nullable String normalizarReferencia(@Nullable String referenciaUrl) {
    if (referenciaUrl == null) {
      return null;
    }
    String limpa = referenciaUrl.trim();
    if (limpa.isEmpty()) {
      return null;
    }
    if (limpa.length() > URL_MAXIMA) {
      throw ErroDeDominio.validacao(
          "A referência externa deve ter no máximo " + URL_MAXIMA + " caracteres.");
    }
    if (!urlHttpValida(limpa)) {
      throw ErroDeDominio.validacao("Informe uma URL http(s) válida ou deixe em branco.");
    }
    return limpa;
  }

  public static boolean urlHttpValida(String url) {
    try {
      URI uri = new URI(url);
      String esquema = uri.getScheme();
      if (esquema == null
          || !(esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https"))) {
        return false;
      }
      @Nullable String host = uri.getHost();
      if (host != null && !host.isBlank()) {
        return true;
      }
      @Nullable String autoridade = uri.getRawAuthority();
      return autoridade != null && !autoridade.isBlank();
    } catch (URISyntaxException erro) {
      return false;
    }
  }

  public static ItemEstudo criar(
      UUID id,
      UUID tarefaId,
      String titulo,
      @Nullable Integer estimativaMinutos,
      @Nullable String referenciaUrl,
      @Nullable LocalDate proximaRevisao,
      int posicao,
      Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new ItemEstudo(
        id,
        tarefaId,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        posicao,
        StatusItemEstudo.NA_FILA,
        proximaRevisao,
        agora,
        agora,
        0,
        null);
  }

  public boolean removido() {
    return removidoEm != null;
  }

  public boolean concluido() {
    return status == StatusItemEstudo.CONCLUIDO;
  }

  public ItemEstudo marcarEmFoco(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    garantirAtivo();
    if (concluido()) {
      throw ErroDeDominio.conflito("Não é possível iniciar foco em um item concluído.");
    }
    if (status == StatusItemEstudo.EM_FOCO) {
      return this;
    }
    return comStatus(StatusItemEstudo.EM_FOCO, agora, proximaRevisao);
  }

  public ItemEstudo registrarEncerramento(
      Instant agora, DecisaoConclusao decisao, @Nullable LocalDate novaRevisao) {
    Objects.requireNonNull(agora, "agora");
    Objects.requireNonNull(decisao, "decisao");
    garantirAtivo();
    StatusItemEstudo novoStatus;
    if (decisao == DecisaoConclusao.CONCLUIR) {
      novoStatus = StatusItemEstudo.CONCLUIDO;
    } else if (status == StatusItemEstudo.EM_FOCO) {
      novoStatus = StatusItemEstudo.NA_FILA;
    } else {
      novoStatus = status;
    }
    LocalDate revisao = novaRevisao != null ? novaRevisao : proximaRevisao;
    return new ItemEstudo(
        id,
        tarefaId,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        posicao,
        novoStatus,
        revisao,
        criadoEm,
        agora,
        versao + 1,
        removidoEm);
  }

  public ItemEstudo concluir(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    garantirAtivo();
    if (concluido()) {
      return this;
    }
    return comStatus(StatusItemEstudo.CONCLUIDO, agora, proximaRevisao);
  }

  public ItemEstudo reabrir(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    garantirAtivo();
    if (status != StatusItemEstudo.CONCLUIDO) {
      return this;
    }
    return comStatus(StatusItemEstudo.NA_FILA, agora, proximaRevisao);
  }

  public ItemEstudo moverPara(int novaPosicao, Instant agora) {
    Objects.requireNonNull(agora, "agora");
    garantirAtivo();
    if (novaPosicao < 0) {
      throw ErroDeDominio.validacao("A posição na fila não pode ser negativa.");
    }
    if (novaPosicao == posicao) {
      return this;
    }
    return new ItemEstudo(
        id,
        tarefaId,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        novaPosicao,
        status,
        proximaRevisao,
        criadoEm,
        agora,
        versao + 1,
        removidoEm);
  }

  public ItemEstudo remover(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    if (removido()) {
      return this;
    }
    return new ItemEstudo(
        id,
        tarefaId,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        posicao,
        status,
        proximaRevisao,
        criadoEm,
        agora,
        versao + 1,
        agora);
  }

  public ItemEstudo restaurar(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    if (!removido()) {
      return this;
    }
    return new ItemEstudo(
        id,
        tarefaId,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        posicao,
        status,
        proximaRevisao,
        criadoEm,
        agora,
        versao + 1,
        null);
  }

  private ItemEstudo comStatus(
      StatusItemEstudo novoStatus, Instant agora, @Nullable LocalDate revisao) {
    return new ItemEstudo(
        id,
        tarefaId,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        posicao,
        novoStatus,
        revisao,
        criadoEm,
        agora,
        versao + 1,
        removidoEm);
  }

  private void garantirAtivo() {
    if (removido()) {
      throw ErroDeDominio.conflito("O item de estudo foi removido.");
    }
  }
}
