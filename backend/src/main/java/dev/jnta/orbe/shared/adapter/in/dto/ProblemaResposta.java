package dev.jnta.orbe.shared.adapter.in.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Schema documentado do corpo de erro RFC 9457 (Problem Details). */
@Schema(
    name = "ProblemDetails",
    description = "Corpo de erro no formato RFC 9457 (Problem Details).")
public record ProblemaResposta(
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "URI que identifica o tipo do problema (about:blank quando genérico).",
            example = "about:blank")
        String type,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Título curto e legível do erro.",
            example = "Conflito de estado")
        String title,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Código HTTP da resposta.",
            example = "409")
        int status,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Detalhe específico do erro.",
            example = "Já existe uma sessão de foco em andamento.")
        String detail,
    @Schema(
            requiredMode = Schema.RequiredMode.REQUIRED,
            description = "Caminho da requisição que falhou.",
            example = "/api/v1/foco/iniciar")
        String instance,
    @Schema(description = "Lista de campos inválidos, presente em erros de validação (400).")
        List<ErroDeCampo> erros) {

  @Schema(name = "ErroDeCampo", description = "Campo inválido em uma resposta 400.")
  public record ErroDeCampo(
      @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "titulo") String campo,
      @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "O título é obrigatório.")
          String mensagem) {}
}
