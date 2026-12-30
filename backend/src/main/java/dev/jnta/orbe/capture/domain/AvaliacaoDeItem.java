package dev.jnta.orbe.capture.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Resultado puro da avaliação de um item: status, motivo e erros por campo. */
public record AvaliacaoDeItem(StatusItemCaptura status, String motivo, Map<String, String> erros) {

  public static final String CAMPO_TITULO = "titulo";
  public static final String CAMPO_ESTIMATIVA = "estimativaMinutos";
  public static final String CAMPO_REFERENCIA = "referenciaUrl";

  public AvaliacaoDeItem {
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(motivo, "motivo");
    erros = Collections.unmodifiableMap(new LinkedHashMap<>(erros));
  }

  public boolean pronto() {
    return status == StatusItemCaptura.PRONTO;
  }
}
