package dev.jnta.orbe.tasks.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Intervalo de trabalho ou pausa de uma sessão de foco. Um intervalo aberto tem {@code fimEm ==
 * null}.
 */
public record IntervaloSessao(
    UUID id, TipoIntervalo tipo, Instant inicioEm, @Nullable Instant fimEm) {

  public IntervaloSessao {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(tipo, "tipo");
    Objects.requireNonNull(inicioEm, "inicioEm");
    if (fimEm != null && fimEm.isBefore(inicioEm)) {
      throw ErroDeDominio.validacao("O fim de um intervalo não pode ser anterior ao seu início.");
    }
  }

  public boolean aberto() {
    return fimEm == null;
  }

  public IntervaloSessao encerrarEm(Instant instante) {
    Objects.requireNonNull(instante, "instante");
    if (fimEm != null) {
      return this;
    }
    if (instante.isBefore(inicioEm)) {
      throw ErroDeDominio.validacao("O fim de um intervalo não pode ser anterior ao seu início.");
    }
    return new IntervaloSessao(id, tipo, inicioEm, instante);
  }

  /** Duração do intervalo até {@code agora}, nunca negativa. */
  public Duration duracao(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    Instant fim = fimEm != null ? fimEm : (agora.isBefore(inicioEm) ? inicioEm : agora);
    Duration duracao = Duration.between(inicioEm, fim);
    return duracao.isNegative() ? Duration.ZERO : duracao;
  }

  /** Pausas não somam tempo trabalhado. */
  public Duration duracaoTrabalho(Instant agora) {
    return tipo == TipoIntervalo.TRABALHO ? duracao(agora) : Duration.ZERO;
  }

  /**
   * Porção de tempo trabalhado deste intervalo dentro da janela [inicioJanela, fimJanela). Pausas
   * não contribuem; intervalo aberto é limitado a {@code agora}; o resultado nunca é negativo.
   */
  public Duration duracaoTrabalhoEntre(Instant inicioJanela, Instant fimJanela, Instant agora) {
    Objects.requireNonNull(inicioJanela, "inicioJanela");
    Objects.requireNonNull(fimJanela, "fimJanela");
    Objects.requireNonNull(agora, "agora");
    if (tipo != TipoIntervalo.TRABALHO || !inicioJanela.isBefore(fimJanela)) {
      return Duration.ZERO;
    }
    Instant inicio = inicioEm.isAfter(inicioJanela) ? inicioEm : inicioJanela;
    Instant fimDoIntervalo = fimEm != null ? fimEm : agora;
    Instant fim = fimDoIntervalo.isBefore(fimJanela) ? fimDoIntervalo : fimJanela;
    if (!fim.isAfter(inicio)) {
      return Duration.ZERO;
    }
    return Duration.between(inicio, fim);
  }
}
