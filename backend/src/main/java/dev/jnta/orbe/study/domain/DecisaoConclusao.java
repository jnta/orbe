package dev.jnta.orbe.study.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Resposta opcional à pergunta “A tarefa terminou?” ao encerrar uma sessão de estudo. */
public enum DecisaoConclusao {
  NAO_INFORMAR("nao_informar"),
  CONCLUIR("concluir"),
  CONTINUA("continua");

  private final String valor;

  DecisaoConclusao(String valor) {
    this.valor = valor;
  }

  public String valor() {
    return valor;
  }

  public static DecisaoConclusao deValor(@Nullable String valor) {
    if (valor == null || valor.isBlank()) {
      return NAO_INFORMAR;
    }
    return switch (valor) {
      case "nao_informar" -> NAO_INFORMAR;
      case "concluir" -> CONCLUIR;
      case "continua" -> CONTINUA;
      default -> throw ErroDeDominio.validacao("Decisão de conclusão inválida: " + valor + ".");
    };
  }

  public static DecisaoConclusao exigir(@Nullable DecisaoConclusao decisao) {
    return Objects.requireNonNullElse(decisao, NAO_INFORMAR);
  }
}
