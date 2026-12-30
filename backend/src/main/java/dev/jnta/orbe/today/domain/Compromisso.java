package dev.jnta.orbe.today.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Compromisso de agenda de um dia local, com início e fim opcional (fim estritamente posterior).
 */
public record Compromisso(
    UUID id,
    String titulo,
    LocalDate dia,
    LocalTime inicio,
    @Nullable LocalTime fim,
    Instant criadoEm) {

  public static final int TITULO_MAXIMO = 120;

  public Compromisso {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(titulo, "titulo");
    titulo = titulo.trim();
    if (titulo.isEmpty()) {
      throw ErroDeDominio.validacao("O título do compromisso é obrigatório.");
    }
    if (titulo.length() > TITULO_MAXIMO) {
      throw ErroDeDominio.validacao(
          "O título do compromisso deve ter no máximo " + TITULO_MAXIMO + " caracteres.");
    }
    Objects.requireNonNull(dia, "dia");
    Objects.requireNonNull(inicio, "inicio");
    if (fim != null && !fim.isAfter(inicio)) {
      throw ErroDeDominio.validacao("O fim deve ser posterior ao início.");
    }
    Objects.requireNonNull(criadoEm, "criadoEm");
  }

  public static Compromisso criar(
      UUID id,
      String titulo,
      LocalDate dia,
      LocalTime inicio,
      @Nullable LocalTime fim,
      Instant criadoEm) {
    return new Compromisso(id, titulo, dia, inicio, fim, criadoEm);
  }
}
