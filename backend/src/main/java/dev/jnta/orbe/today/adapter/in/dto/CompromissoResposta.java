package dev.jnta.orbe.today.adapter.in.dto;

import dev.jnta.orbe.today.domain.Compromisso;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(description = "Compromisso da agenda de um dia local.")
public record CompromissoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Dia local do compromisso (fuso do servidor configurado).")
        LocalDate dia,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Horário de início no formato HH:mm.",
            pattern = "^([01]\\d|2[0-3]):[0-5]\\d$",
            example = "14:00")
        String inicio,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description =
                "Horário de fim HH:mm; null quando não informado (fora do tempo reservado).",
            pattern = "^([01]\\d|2[0-3]):[0-5]\\d$",
            example = "15:30")
        @Nullable String fim,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant criadoEm) {

  public static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

  public static CompromissoResposta de(Compromisso compromisso) {
    return new CompromissoResposta(
        compromisso.id(),
        compromisso.titulo(),
        compromisso.dia(),
        compromisso.inicio().format(FORMATO_HORA),
        compromisso.fim() == null ? null : compromisso.fim().format(FORMATO_HORA),
        compromisso.criadoEm());
  }
}
