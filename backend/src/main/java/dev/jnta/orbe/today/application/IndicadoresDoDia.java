package dev.jnta.orbe.today.application;

/**
 * Indicadores do dia. {@code null} representa dado indisponível/ausente (exibido como "Sem
 * registro"); zero é valor observado e nunca é trocado por null.
 */
public record IndicadoresDoDia(
    Long focoTrabalhadoMs,
    Long tempoReservadoMs,
    int compromissosSemDuracao,
    Integer tarefasConcluidasHoje) {}
