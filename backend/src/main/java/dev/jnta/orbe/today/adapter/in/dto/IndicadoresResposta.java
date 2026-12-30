package dev.jnta.orbe.today.adapter.in.dto;

import dev.jnta.orbe.today.application.IndicadoresDoDia;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/**
 * Indicadores do dia. Campos numéricos são anuláveis para distinguir zero observado de dado
 * indisponível ("Sem registro"); no recorte atual os cálculos retornam 0 quando não há registros.
 */
@Schema(
    description = "Indicadores estáveis de Hoje; 0 observado é distinto de null (Sem registro).")
public record IndicadoresResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Foco trabalhado hoje em ms (pausas descontadas); 0 é observado.")
        @Nullable Long focoTrabalhadoMs,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Soma dos compromissos do dia com início e fim; 0 é observado.")
        @Nullable Long tempoReservadoMs,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Compromissos sem fim, excluídos do tempo reservado, com aviso na UI.")
        int compromissosSemDuracao,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Tarefas concluídas hoje; 0 é observado.")
        @Nullable Integer tarefasConcluidasHoje) {

  public static IndicadoresResposta de(IndicadoresDoDia indicadores) {
    return new IndicadoresResposta(
        indicadores.focoTrabalhadoMs(),
        indicadores.tempoReservadoMs(),
        indicadores.compromissosSemDuracao(),
        indicadores.tarefasConcluidasHoje());
  }
}
