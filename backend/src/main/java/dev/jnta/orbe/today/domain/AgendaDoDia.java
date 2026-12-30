package dev.jnta.orbe.today.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Regras puras da agenda de um dia local: ordenação, próximo compromisso e tempo reservado. */
public record AgendaDoDia(LocalDate dia, List<Compromisso> compromissos) {

  private static final Comparator<Compromisso> ORDEM =
      Comparator.comparing(Compromisso::inicio)
          .thenComparing(Compromisso::criadoEm)
          .thenComparing(compromisso -> compromisso.id().toString());

  public AgendaDoDia {
    Objects.requireNonNull(dia, "dia");
    compromissos = List.copyOf(Objects.requireNonNull(compromissos, "compromissos"));
  }

  public List<Compromisso> ordenados() {
    return compromissos.stream().sorted(ORDEM).toList();
  }

  /**
   * Próximo compromisso: primeiro um em andamento (início <= agora < fim, apenas com fim informado)
   * e, se não houver, o primeiro que começa em agora ou depois (inclui compromisso sem fim).
   * Compromissos sem fim já iniciados não são inventados como em andamento.
   */
  public Optional<ProximoCompromisso> proximo(LocalTime agora) {
    Objects.requireNonNull(agora, "agora");
    List<Compromisso> ordenados = ordenados();
    for (Compromisso compromisso : ordenados) {
      if (compromisso.fim() != null
          && !agora.isBefore(compromisso.inicio())
          && agora.isBefore(compromisso.fim())) {
        return Optional.of(new ProximoCompromisso(compromisso, true));
      }
    }
    return ordenados.stream()
        .filter(compromisso -> !compromisso.inicio().isBefore(agora))
        .findFirst()
        .map(compromisso -> new ProximoCompromisso(compromisso, false));
  }

  /**
   * Tempo reservado soma apenas compromissos com início e fim; compromissos sem duração são
   * contados à parte e nunca geram valor negativo.
   */
  public ResumoReservado resumoReservado() {
    long totalMs = 0;
    int comDuracao = 0;
    int semDuracao = 0;
    for (Compromisso compromisso : compromissos) {
      if (compromisso.fim() == null) {
        semDuracao++;
      } else {
        totalMs += Duration.between(compromisso.inicio(), compromisso.fim()).toMillis();
        comDuracao++;
      }
    }
    return new ResumoReservado(totalMs, comDuracao, semDuracao);
  }

  public record ProximoCompromisso(Compromisso compromisso, boolean emAndamento) {
    public ProximoCompromisso {
      Objects.requireNonNull(compromisso, "compromisso");
    }
  }

  public record ResumoReservado(long tempoReservadoMs, int comDuracao, int semDuracao) {
    public ResumoReservado {
      if (tempoReservadoMs < 0 || comDuracao < 0 || semDuracao < 0) {
        throw new IllegalArgumentException("Resumo reservado não pode ter valores negativos.");
      }
    }
  }
}
