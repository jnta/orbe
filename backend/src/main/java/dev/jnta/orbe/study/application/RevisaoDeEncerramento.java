package dev.jnta.orbe.study.application;

import dev.jnta.orbe.study.domain.DecisaoConclusao;
import dev.jnta.orbe.study.domain.Dificuldade;
import java.time.LocalDate;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Respostas opcionais da revisão ao encerrar uma sessão de estudo. */
public record RevisaoDeEncerramento(
    DecisaoConclusao decisaoConclusao,
    @Nullable Dificuldade dificuldade,
    @Nullable LocalDate proximaRevisao) {

  public RevisaoDeEncerramento {
    Objects.requireNonNull(decisaoConclusao, "decisaoConclusao");
  }

  public static RevisaoDeEncerramento padrao() {
    return new RevisaoDeEncerramento(DecisaoConclusao.NAO_INFORMAR, null, null);
  }
}
