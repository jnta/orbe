package dev.jnta.orbe.today.adapter.in.dto;

import dev.jnta.orbe.today.application.LeituraDeHoje;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

@Schema(
    description =
        "Leitura agregada do dia: agenda, próximo compromisso, próxima tarefa e indicadores.")
public record HojeResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Dia local (fuso do servidor).")
        LocalDate dia,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Instante de geração da leitura.")
        Instant geradoEm,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<CompromissoResposta> compromissos,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Próximo compromisso ou null se não houver restante hoje.")
        @Nullable ProximoCompromissoResposta proximoCompromisso,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Tarefa aberta mais antiga ou null se não houver tarefa aberta.")
        @Nullable ProximaTarefaResposta proximaTarefa,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) IndicadoresResposta indicadores,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Descoberta contextual ou null quando não há evidência mínima.")
        @Nullable DescobertaResposta descoberta) {

  public static HojeResposta de(LeituraDeHoje leitura) {
    return new HojeResposta(
        leitura.dia(),
        leitura.geradoEm(),
        leitura.compromissos().stream().map(CompromissoResposta::de).toList(),
        leitura.proximoCompromisso() == null
            ? null
            : ProximoCompromissoResposta.de(leitura.proximoCompromisso()),
        leitura.proximaTarefa() == null ? null : ProximaTarefaResposta.de(leitura.proximaTarefa()),
        IndicadoresResposta.de(leitura.indicadores()),
        leitura.descoberta() == null ? null : DescobertaResposta.de(leitura.descoberta()));
  }
}
