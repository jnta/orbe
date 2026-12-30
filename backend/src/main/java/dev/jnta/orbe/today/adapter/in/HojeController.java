package dev.jnta.orbe.today.adapter.in;

import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.shared.adapter.in.dto.ProblemaResposta;
import dev.jnta.orbe.today.adapter.in.dto.CompromissoResposta;
import dev.jnta.orbe.today.adapter.in.dto.CriarCompromissoRequisicao;
import dev.jnta.orbe.today.adapter.in.dto.HojeResposta;
import dev.jnta.orbe.today.application.ServicoHoje;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalTime;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hoje")
@Tag(name = "Hoje")
@SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_COOKIE)
public class HojeController {

  private final ServicoHoje servico;

  public HojeController(ServicoHoje servico) {
    this.servico = servico;
  }

  @GetMapping
  @Operation(
      operationId = "lerHoje",
      summary =
          "Leitura do dia: agenda, próximo compromisso, próxima tarefa, indicadores e descoberta")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Leitura agregada do dia local",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = HojeResposta.class))),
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
  public HojeResposta ler() {
    return HojeResposta.de(servico.lerHoje());
  }

  @PostMapping("/compromissos")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(operationId = "criarCompromisso", summary = "Cria um compromisso no dia local de hoje")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Compromisso criado",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CompromissoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Título/horários inválidos ou fim não posterior ao início",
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
  public CompromissoResposta criar(@Valid @RequestBody CriarCompromissoRequisicao requisicao) {
    LocalTime inicio = LocalTime.parse(requisicao.inicio(), CompromissoResposta.FORMATO_HORA);
    @Nullable LocalTime fim = parserHoraOpcional(requisicao.fim());
    return CompromissoResposta.de(servico.criarCompromisso(requisicao.titulo(), inicio, fim));
  }

  @DeleteMapping("/compromissos/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(operationId = "removerCompromisso", summary = "Remove um compromisso pelo id")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Compromisso removido"),
    @ApiResponse(
        responseCode = "400",
        description = "Id de compromisso com formato inválido",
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
        description = "Compromisso não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public void remover(@PathVariable UUID id) {
    servico.removerCompromisso(id);
  }

  private static @Nullable LocalTime parserHoraOpcional(@Nullable String hora) {
    return hora == null ? null : LocalTime.parse(hora, CompromissoResposta.FORMATO_HORA);
  }
}
