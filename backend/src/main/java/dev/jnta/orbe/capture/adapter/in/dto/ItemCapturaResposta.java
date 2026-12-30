package dev.jnta.orbe.capture.adapter.in.dto;

import dev.jnta.orbe.capture.application.CapturaDetalhada;
import dev.jnta.orbe.capture.domain.AvaliacaoDeItem;
import dev.jnta.orbe.capture.domain.ItemDeCaptura;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Schema(description = "Item editável de uma captura, com status calculado e erros por campo.")
public record ItemCapturaResposta(
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Posição original do item na captura (base 0).")
        int ordem,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Trecho original do texto que originou o item.")
        String trecho,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Tipo do item: tarefa ou estudo.",
            allowableValues = {"tarefa", "estudo"})
        String tipo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String titulo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Duração estimada em minutos (estudo), ou null.")
        @Nullable Integer estimativaMinutos,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true,
            description = "Referência externa (estudo), ou null.")
        @Nullable String referenciaUrl,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "true quando a frase de origem foi classificada como ambígua.")
        boolean origemAmbigua,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "true quando o usuário confirmou a interpretação da frase ambígua.")
        boolean ambiguidadeResolvida,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "true quando o usuário escolheu manter o item como novo apesar de duplicata.")
        boolean forcarNovo,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description =
                "Status calculado: pronto, pendente_duplicata, pendente_revisao, pendente_estudo"
                    + " ou invalido.",
            allowableValues = {
              "pronto",
              "pendente_duplicata",
              "pendente_revisao",
              "pendente_estudo",
              "invalido"
            })
        String status,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Motivo legível do status (vazio quando pronto).")
        String motivo,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ErroDeItemCapturaResposta> erros) {

  public static ItemCapturaResposta de(CapturaDetalhada.ItemAvaliado avaliado) {
    ItemDeCaptura item = avaliado.item();
    AvaliacaoDeItem avaliacao = avaliado.avaliacao();
    Map<String, String> erros = avaliacao.erros();
    List<ErroDeItemCapturaResposta> errosResposta =
        erros.entrySet().stream()
            .map(entrada -> new ErroDeItemCapturaResposta(entrada.getKey(), entrada.getValue()))
            .toList();
    return new ItemCapturaResposta(
        item.id(),
        item.ordem(),
        item.trecho(),
        item.tipo().valor(),
        item.titulo(),
        item.estimativaMinutos(),
        item.referenciaUrl(),
        item.origemAmbigua(),
        item.ambiguidadeResolvida(),
        item.forcarNovo(),
        avaliacao.status().valor(),
        avaliacao.motivo(),
        errosResposta);
  }
}
