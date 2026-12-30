package dev.jnta.orbe.capture.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Rascunho de captura textual: texto original preservado e estado aberto/confirmado. */
public record Captura(
    UUID id,
    String chaveIdempotencia,
    String textoOriginal,
    StatusCaptura status,
    Instant criadaEm,
    Instant atualizadaEm) {

  public static final int TEXTO_MAXIMO = 4000;
  public static final int CHAVE_MAXIMA = 120;

  public Captura {
    Objects.requireNonNull(id, "id");
    chaveIdempotencia = validarChave(chaveIdempotencia);
    validarTexto(textoOriginal);
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(criadaEm, "criadaEm");
    Objects.requireNonNull(atualizadaEm, "atualizadaEm");
  }

  public static Captura criar(
      UUID id, String chaveIdempotencia, String textoOriginal, Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new Captura(id, chaveIdempotencia, textoOriginal, StatusCaptura.ABERTA, agora, agora);
  }

  public static String validarChave(String chave) {
    Objects.requireNonNull(chave, "chave");
    String limpa = chave.trim();
    if (limpa.isEmpty()) {
      throw ErroDeDominio.validacao("A chave de idempotência é obrigatória.");
    }
    if (limpa.length() > CHAVE_MAXIMA) {
      throw ErroDeDominio.validacao(
          "A chave de idempotência deve ter no máximo " + CHAVE_MAXIMA + " caracteres.");
    }
    return limpa;
  }

  public static void validarTexto(String texto) {
    if (texto == null || texto.trim().isEmpty()) {
      throw ErroDeDominio.validacao("O texto da captura é obrigatório.");
    }
    if (texto.length() > TEXTO_MAXIMO) {
      throw ErroDeDominio.validacao(
          "O texto da captura deve ter no máximo " + TEXTO_MAXIMO + " caracteres.");
    }
  }

  public boolean aberta() {
    return status == StatusCaptura.ABERTA;
  }

  public Captura atualizadaEm(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new Captura(id, chaveIdempotencia, textoOriginal, status, criadaEm, agora);
  }

  public Captura confirmadaEm(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new Captura(
        id, chaveIdempotencia, textoOriginal, StatusCaptura.CONFIRMADA, criadaEm, agora);
  }
}
