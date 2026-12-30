package dev.jnta.orbe.capture.adapter.in;

import dev.jnta.orbe.capture.adapter.in.dto.CapturaResposta;
import dev.jnta.orbe.capture.adapter.in.dto.ConfirmacaoResposta;
import dev.jnta.orbe.capture.adapter.in.dto.ConfirmarCapturaRequisicao;
import dev.jnta.orbe.capture.adapter.in.dto.CriarCapturaRequisicao;
import dev.jnta.orbe.capture.adapter.in.dto.EditarItemCapturaRequisicao;
import dev.jnta.orbe.capture.adapter.in.dto.RascunhoResposta;
import dev.jnta.orbe.capture.application.ResultadoDeConfirmacao;
import dev.jnta.orbe.capture.application.ResultadoDeCriacao;
import dev.jnta.orbe.capture.application.ServicoDeCaptura;
import dev.jnta.orbe.capture.domain.TipoItemCaptura;
import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.shared.adapter.in.dto.ProblemaResposta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/capturas")
@Tag(name = "Capturas")
@SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_COOKIE)
public class CapturasController {

  private final ServicoDeCaptura servico;

  public CapturasController(ServicoDeCaptura servico) {
    this.servico = servico;
  }

  @GetMapping("/rascunho")
  @Operation(
      operationId = "lerRascunhoCaptura",
      summary = "Lê o rascunho de captura aberto, se houver")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Rascunho aberto ou captura=null",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = RascunhoResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public RascunhoResposta lerRascunho() {
    return new RascunhoResposta(servico.rascunho().map(CapturaResposta::de).orElse(null));
  }

  @PostMapping
  @Operation(
      operationId = "criarCaptura",
      summary = "Interpreta um texto em português e cria (ou reenvia) o rascunho de captura")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Rascunho criado com itens avaliados",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CapturaResposta.class))),
    @ApiResponse(
        responseCode = "200",
        description = "Replay idempotente da mesma chave com o mesmo texto",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CapturaResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Texto vazio/longo demais, chave inválida ou nenhum item reconhecido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Já existe rascunho aberto ou a chave foi usada com outro texto",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public ResponseEntity<CapturaResposta> criar(
      @Valid @RequestBody CriarCapturaRequisicao requisicao) {
    ResultadoDeCriacao resultado =
        servico.criarRascunho(requisicao.texto(), requisicao.chaveIdempotencia());
    HttpStatus status = resultado.criada() ? HttpStatus.CREATED : HttpStatus.OK;
    return ResponseEntity.status(status).body(CapturaResposta.de(resultado.captura()));
  }

  @PatchMapping("/{id}/itens/{itemId}")
  @Operation(
      operationId = "editarItemCaptura",
      summary = "Edita tipo, título e campos de estudo de um item do rascunho")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Captura atualizada com status recalculados",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CapturaResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Corpo inválido ou id com formato inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Captura ou item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Captura já confirmada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public CapturaResposta editarItem(
      @PathVariable UUID id,
      @PathVariable UUID itemId,
      @Valid @RequestBody EditarItemCapturaRequisicao requisicao) {
    return CapturaResposta.de(
        servico.editarItem(
            id,
            itemId,
            requisicao.titulo(),
            TipoItemCaptura.deValor(requisicao.tipo()),
            requisicao.estimativaMinutos(),
            requisicao.referenciaUrl()));
  }

  @PostMapping("/{id}/itens/{itemId}/manter-como-novo")
  @Operation(
      operationId = "manterItemCapturaComoNovo",
      summary = "Marca um item sinalizado como duplicata para ser mantido como novo")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Captura atualizada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CapturaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Captura ou item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Captura já confirmada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public CapturaResposta manterComoNovo(@PathVariable UUID id, @PathVariable UUID itemId) {
    return CapturaResposta.de(servico.manterComoNovo(id, itemId));
  }

  @PostMapping("/{id}/itens/{itemId}/confirmar-interpretacao")
  @Operation(
      operationId = "confirmarInterpretacaoItemCaptura",
      summary = "Confirma a interpretação de um item sinalizado como ambíguo")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Captura atualizada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CapturaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Captura ou item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Captura já confirmada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public CapturaResposta confirmarInterpretacao(@PathVariable UUID id, @PathVariable UUID itemId) {
    return CapturaResposta.de(servico.confirmarInterpretacao(id, itemId));
  }

  @DeleteMapping("/{id}/itens/{itemId}")
  @Operation(
      operationId = "descartarItemCaptura",
      summary = "Descartar um item do rascunho sem gravar nada no domínio")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Captura atualizada sem o item",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CapturaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Captura ou item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Captura já confirmada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public CapturaResposta descartarItem(@PathVariable UUID id, @PathVariable UUID itemId) {
    return CapturaResposta.de(servico.descartarItem(id, itemId));
  }

  @PostMapping("/{id}/confirmar")
  @Operation(
      operationId = "confirmarCaptura",
      summary = "Confirma explicitamente itens prontos (tarefas e estudos), de forma idempotente")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Itens prontos criados; pendentes permanecem no rascunho",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ConfirmacaoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Chave de confirmação vazia/longa ou id inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Captura não encontrada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Não há itens prontos, captura já confirmada ou chave usada em outra captura",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public ConfirmacaoResposta confirmar(
      @PathVariable UUID id, @Valid @RequestBody ConfirmarCapturaRequisicao requisicao) {
    ResultadoDeConfirmacao resultado = servico.confirmar(id, requisicao.chaveIdempotencia());
    return ConfirmacaoResposta.de(resultado);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "descartarCaptura",
      summary = "Descarta um rascunho aberto e seus itens sem gravar nada no domínio")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Rascunho descartado"),
    @ApiResponse(
        responseCode = "401",
        description = "Sem sessão autenticada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "Acesso negado ou CSRF inválido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Captura não encontrada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Captura já confirmada não pode ser descartada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public void descartar(@PathVariable UUID id) {
    servico.descartar(id);
  }
}
