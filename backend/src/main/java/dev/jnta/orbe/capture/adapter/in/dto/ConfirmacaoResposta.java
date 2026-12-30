package dev.jnta.orbe.capture.adapter.in.dto;

import dev.jnta.orbe.capture.application.ResultadoDeConfirmacao;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(
    description =
        "Resultado idempotente da confirmação: itens criados e rascunho restante, se houver"
            + " pendências.")
public record ConfirmacaoResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID capturaId,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String chaveIdempotencia,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemCriadoResposta> itensCriados,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description =
                "Captura aberta remanescente com itens pendentes, ou null quando o rascunho foi"
                    + " concluído.")
        @Nullable CapturaResposta captura) {

  public static ConfirmacaoResposta de(ResultadoDeConfirmacao resultado) {
    return new ConfirmacaoResposta(
        resultado.capturaId(),
        resultado.chaveIdempotencia(),
        resultado.itensCriados().stream().map(ItemCriadoResposta::de).toList(),
        resultado.capturaRestante() == null
            ? null
            : CapturaResposta.de(resultado.capturaRestante()));
  }
}
