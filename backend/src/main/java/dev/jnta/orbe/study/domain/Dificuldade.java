package dev.jnta.orbe.study.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import org.jspecify.annotations.Nullable;

/** Dificuldade percebida opcional ao encerrar uma sessão de estudo. */
public enum Dificuldade {
  TRANQUILA("tranquila"),
  ALGUMA_DIFICULDADE("alguma_dificuldade"),
  DIFICIL("dificil");

  private final String valor;

  Dificuldade(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static @Nullable Dificuldade deValor(@Nullable String valor) {
    if (valor == null || valor.isBlank()) {
      return null;
    }
    return switch (valor) {
      case "tranquila" -> TRANQUILA;
      case "alguma_dificuldade" -> ALGUMA_DIFICULDADE;
      case "dificil" -> DIFICIL;
      default -> throw ErroDeDominio.validacao("Dificuldade inválida: " + valor + ".");
    };
  }
}
