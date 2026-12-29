package dev.jnta.orbe.tasks.adapter.in;

import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.shared.adapter.in.dto.ProblemaResposta;
import dev.jnta.orbe.tasks.adapter.in.dto.CriarTarefaRequisicao;
import dev.jnta.orbe.tasks.adapter.in.dto.TarefaResposta;
import dev.jnta.orbe.tasks.application.ServicoTarefas;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tarefas")
@Tag(name = "Tarefas")
@SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_COOKIE)
public class TarefaController {

  private final ServicoTarefas servico;

  public TarefaController(ServicoTarefas servico) {
    this.servico = servico;
  }

  @GetMapping
  @Operation(summary = "Lista as tarefas, mais recentes primeiro")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Tarefas da mais recente para a mais antiga",
        content =
            @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = TarefaResposta.class)))),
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
  public List<TarefaResposta> listar() {
    return servico.listar().stream().map(TarefaResposta::de).toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(summary = "Cria uma tarefa aberta")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Tarefa criada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = TarefaResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Título ausente, em branco ou longo demais",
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
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public TarefaResposta criar(@Valid @RequestBody CriarTarefaRequisicao requisicao) {
    return TarefaResposta.de(servico.criar(requisicao.titulo()));
  }

  @PostMapping("/{id}/concluir")
  @Operation(summary = "Conclui uma tarefa (idempotente; exige foco encerrado)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Tarefa concluída",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = TarefaResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id de tarefa com formato inválido",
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
        description = "Há foco aberto nesta tarefa ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public TarefaResposta concluir(@PathVariable UUID id) {
    return TarefaResposta.de(servico.concluir(id));
  }
}
