package dev.jnta.orbe.capture.adapter.in.dto;

import dev.jnta.orbe.capture.domain.ItemCriado;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Item criado no domínio de destino por uma confirmação explícita.")
public record ItemCriadoResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tipo do item criado: tarefa ou estudo.",
            allowableValues = {"tarefa", "estudo"})
        String tipo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Id do registro criado no domínio de destino.")
        UUID referenciaId) {

  public static ItemCriadoResposta de(ItemCriado item) {
    return new ItemCriadoResposta(item.tipo().valor(), item.titulo(), item.referenciaId());
  }
}
