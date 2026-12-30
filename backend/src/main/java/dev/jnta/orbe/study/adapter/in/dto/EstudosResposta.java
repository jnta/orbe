package dev.jnta.orbe.study.adapter.in.dto;

import dev.jnta.orbe.study.application.LeituraDeEstudos;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Fila de estudos ordenada e resumo observado.")
public record EstudosResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemEstudoResposta> itens,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ResumoEstudoResposta resumo) {

  public static EstudosResposta de(LeituraDeEstudos leitura) {
    return new EstudosResposta(
        leitura.itens().stream().map(ItemEstudoResposta::de).toList(),
        ResumoEstudoResposta.de(leitura.resumo()));
  }
}
