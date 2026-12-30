package dev.jnta.orbe.study.application;

import dev.jnta.orbe.study.domain.ResumoDeEstudo;
import java.util.List;
import java.util.Objects;

/** Leitura completa da mesa de estudos: fila ordenada e resumo observado. */
public record LeituraDeEstudos(List<EstudoDetalhado> itens, ResumoDeEstudo resumo) {

  public LeituraDeEstudos {
    itens = List.copyOf(Objects.requireNonNull(itens, "itens"));
    Objects.requireNonNull(resumo, "resumo");
  }
}
