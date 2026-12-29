package dev.jnta.orbe.shared;

import java.util.Objects;

/**
 * Erro de regra de domínio, sem dependência de framework; mapeado para Problem Details no adapter
 * HTTP.
 */
public final class ErroDeDominio extends RuntimeException {

  public enum Motivo {
    VALIDACAO,
    NAO_ENCONTRADO,
    CONFLITO,
    NAO_AUTENTICADO,
    MUITAS_TENTATIVAS
  }

  private final Motivo motivo;

  private ErroDeDominio(Motivo motivo, String mensagem) {
    super(Objects.requireNonNull(mensagem));
    this.motivo = Objects.requireNonNull(motivo);
  }

  public static ErroDeDominio validacao(String mensagem) {
    return new ErroDeDominio(Motivo.VALIDACAO, mensagem);
  }

  public static ErroDeDominio naoEncontrado(String mensagem) {
    return new ErroDeDominio(Motivo.NAO_ENCONTRADO, mensagem);
  }

  public static ErroDeDominio conflito(String mensagem) {
    return new ErroDeDominio(Motivo.CONFLITO, mensagem);
  }

  public static ErroDeDominio naoAutenticado(String mensagem) {
    return new ErroDeDominio(Motivo.NAO_AUTENTICADO, mensagem);
  }

  public static ErroDeDominio muitasTentativas(String mensagem) {
    return new ErroDeDominio(Motivo.MUITAS_TENTATIVAS, mensagem);
  }

  public Motivo motivo() {
    return motivo;
  }
}
