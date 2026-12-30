package dev.jnta.orbe.today.adapter.in.dto;

import dev.jnta.orbe.today.domain.RegistroFocoDiario;
import dev.jnta.orbe.today.domain.ResultadoDeDescoberta;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Schema(
    description =
        "Descoberta contextual com evidência mínima: >= 4 dias com registro em cada janela de 7"
            + " dias completos e totais arredondados ao minuto diferentes.")
public record DescobertaResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Início da janela recente de 7 dias completos terminando ontem.")
        LocalDate periodoInicio,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Fim da janela recente.")
        LocalDate periodoFim,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Início da janela de comparação.")
        LocalDate comparacaoInicio,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Fim da janela de comparação.")
        LocalDate comparacaoFim,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalPeriodoMs,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalComparacaoMs,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int diasComRegistroPeriodo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int diasComRegistroComparacao,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        List<RegistroDescobertaResposta> registros) {

  public static DescobertaResposta de(ResultadoDeDescoberta resultado) {
    List<RegistroDescobertaResposta> registros = new ArrayList<>();
    for (RegistroFocoDiario registro : resultado.registrosPeriodo()) {
      registros.add(new RegistroDescobertaResposta(registro.dia(), "atual", registro.duracaoMs()));
    }
    for (RegistroFocoDiario registro : resultado.registrosComparacao()) {
      registros.add(
          new RegistroDescobertaResposta(registro.dia(), "anterior", registro.duracaoMs()));
    }
    registros.sort(
        Comparator.comparing(RegistroDescobertaResposta::dia)
            .thenComparing(RegistroDescobertaResposta::semana));
    return new DescobertaResposta(
        resultado.periodoInicio(),
        resultado.periodoFim(),
        resultado.comparacaoInicio(),
        resultado.comparacaoFim(),
        resultado.totalPeriodoMs(),
        resultado.totalComparacaoMs(),
        resultado.diasComRegistroPeriodo(),
        resultado.diasComRegistroComparacao(),
        List.copyOf(registros));
  }
}
