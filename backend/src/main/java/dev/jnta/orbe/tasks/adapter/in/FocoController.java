package dev.jnta.orbe.tasks.adapter.in;

import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.shared.adapter.in.dto.ProblemaResposta;
import dev.jnta.orbe.tasks.adapter.in.dto.IniciarFocoRequisicao;
import dev.jnta.orbe.tasks.adapter.in.dto.SessaoAtivaResposta;
import dev.jnta.orbe.tasks.adapter.in.dto.SessaoFocoResposta;
import dev.jnta.orbe.tasks.adapter.in.dto.SessaoHistoricoResposta;
import dev.jnta.orbe.tasks.application.ServicoFoco;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/foco")
@Tag(name = "Foco")
@SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_COOKIE)
public class FocoController {

  private final ServicoFoco servico;

  public FocoController(ServicoFoco servico) {
    this.servico = servico;
  }

  @GetMapping("/ativa")
  @Operation(summary = "Consulta a sessão de foco aberta, se houver")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão aberta ou ativa=false com sessao=null",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoAtivaResposta.class))),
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
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoAtivaResposta ativa() {
    return servico.ativa().map(SessaoAtivaResposta::de).orElseGet(SessaoAtivaResposta::vazia);
  }

  @PostMapping("/iniciar")
  @Operation(summary = "Inicia foco em uma tarefa (idempotente para a mesma tarefa)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão de foco ativa",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoFocoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Corpo inválido",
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
        description = "Tarefa não encontrada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Já existe sessão de outra tarefa ou a tarefa está concluída",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoFocoResposta iniciar(@Valid @RequestBody IniciarFocoRequisicao requisicao) {
    return SessaoFocoResposta.de(servico.iniciar(requisicao.tarefaId()));
  }

  @PostMapping("/{id}/pausar")
  @Operation(summary = "Pausa a sessão de foco")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão pausada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoFocoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id inválido ou instante anterior ao início",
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
        description = "Sessão não encontrada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "A sessão não está ativa ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoFocoResposta pausar(@PathVariable UUID id) {
    return SessaoFocoResposta.de(servico.pausar(id));
  }

  @PostMapping("/{id}/retomar")
  @Operation(summary = "Retoma a sessão de foco pausada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão retomada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoFocoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id inválido ou instante anterior ao início da pausa",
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
        description = "Sessão não encontrada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "A sessão não está pausada ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoFocoResposta retomar(@PathVariable UUID id) {
    return SessaoFocoResposta.de(servico.retomar(id));
  }

  @PostMapping("/{id}/encerrar")
  @Operation(summary = "Encerra a sessão de foco (idempotente; não conclui a tarefa)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão encerrada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoFocoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id inválido ou instante anterior ao início do intervalo aberto",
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
        description = "Sessão não encontrada",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Conflito de versão ao encerrar a sessão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoFocoResposta encerrar(@PathVariable UUID id) {
    return SessaoFocoResposta.de(servico.encerrar(id));
  }

  @GetMapping("/historico")
  @Operation(summary = "Lista sessões encerradas com a duração trabalhada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessões encerradas, mais recentes primeiro",
        content =
            @Content(
                mediaType = "application/json",
                array =
                    @ArraySchema(
                        schema = @Schema(implementation = SessaoHistoricoResposta.class)))),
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
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public List<SessaoHistoricoResposta> historico() {
    return servico.historico().stream().map(SessaoHistoricoResposta::de).toList();
  }
}
