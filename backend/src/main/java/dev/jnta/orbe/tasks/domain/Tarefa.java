package dev.jnta.orbe.tasks.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Tarefa compartilhada do Orbe. Encerrar foco não altera o status: apenas {@link
 * #concluir(Instant)} marca a tarefa como concluída.
 */
public record Tarefa(
    UUID id,
    String titulo,
    StatusTarefa status,
    Instant criadaEm,
    Instant atualizadaEm,
    long versao) {

  public static final int TITULO_MAXIMO = 200;

  public Tarefa {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(titulo, "titulo");
    titulo = titulo.trim();
    if (titulo.isEmpty()) {
      throw ErroDeDominio.validacao("O título da tarefa é obrigatório.");
    }
    if (titulo.length() > TITULO_MAXIMO) {
      throw ErroDeDominio.validacao(
          "O título da tarefa deve ter no máximo " + TITULO_MAXIMO + " caracteres.");
    }
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(criadaEm, "criadaEm");
    Objects.requireNonNull(atualizadaEm, "atualizadaEm");
    if (versao < 0) {
      throw ErroDeDominio.validacao("A versão da tarefa não pode ser negativa.");
    }
  }

  public static Tarefa criar(UUID id, String titulo, Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new Tarefa(id, titulo, StatusTarefa.ABERTA, agora, agora, 0);
  }

  public Tarefa reabrir(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    if (status == StatusTarefa.ABERTA) {
      return this;
    }
    return new Tarefa(id, titulo, StatusTarefa.ABERTA, criadaEm, agora, versao + 1);
  }

  public Tarefa concluir(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    if (status == StatusTarefa.CONCLUIDA) {
      return this;
    }
    return new Tarefa(id, titulo, StatusTarefa.CONCLUIDA, criadaEm, agora, versao + 1);
  }

  public boolean aberta() {
    return status == StatusTarefa.ABERTA;
  }
}
