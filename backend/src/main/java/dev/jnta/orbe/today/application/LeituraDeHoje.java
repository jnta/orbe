package dev.jnta.orbe.today.application;

import dev.jnta.orbe.tasks.TarefaAbertaResumo;
import dev.jnta.orbe.today.domain.AgendaDoDia.ProximoCompromisso;
import dev.jnta.orbe.today.domain.Compromisso;
import dev.jnta.orbe.today.domain.ResultadoDeDescoberta;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Leitura agregada do dia produzida pelo módulo {@code today}. */
public record LeituraDeHoje(
    LocalDate dia,
    Instant geradoEm,
    List<Compromisso> compromissos,
    @Nullable ProximoCompromisso proximoCompromisso,
    @Nullable TarefaAbertaResumo proximaTarefa,
    IndicadoresDoDia indicadores,
    @Nullable ResultadoDeDescoberta descoberta) {}
