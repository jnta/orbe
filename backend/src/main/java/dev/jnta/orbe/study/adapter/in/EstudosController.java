package dev.jnta.orbe.study.adapter.in;

import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.shared.adapter.in.dto.ProblemaResposta;
import dev.jnta.orbe.study.NovoItemDeEstudo;
import dev.jnta.orbe.study.adapter.in.dto.CriarItemEstudoRequisicao;
import dev.jnta.orbe.study.adapter.in.dto.EncerrarSessaoEstudoRequisicao;
import dev.jnta.orbe.study.adapter.in.dto.EstudosResposta;
import dev.jnta.orbe.study.adapter.in.dto.ItemEstudoResposta;
import dev.jnta.orbe.study.adapter.in.dto.MoverItemEstudoRequisicao;
import dev.jnta.orbe.study.adapter.in.dto.SessaoEstudoEmAndamentoResposta;
import dev.jnta.orbe.study.adapter.in.dto.SessaoEstudoEncerradaResposta;
import dev.jnta.orbe.study.application.RevisaoDeEncerramento;
import dev.jnta.orbe.study.application.ServicoEstudos;
import dev.jnta.orbe.study.domain.DecisaoConclusao;
import dev.jnta.orbe.study.domain.Dificuldade;
import dev.jnta.orbe.study.domain.DirecaoMovimento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/estudos")
@Tag(name = "Estudos")
@SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_COOKIE)
public class EstudosController {

  private final ServicoEstudos servico;

  public EstudosController(ServicoEstudos servico) {
    this.servico = servico;
  }

  @GetMapping
  @Operation(
      operationId = "listarEstudos",
      summary = "Lista a fila de estudos ordenada, com sessões e resumo observado")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Fila e resumo de estudos",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = EstudosResposta.class))),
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
  public EstudosResposta listar() {
    return EstudosResposta.de(servico.listar());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      operationId = "criarEstudo",
      summary = "Cria um item de estudo e a tarefa compartilhada associada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Item criado no fim da fila",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ItemEstudoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Título/estimativa/URL inválidos",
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
  public ItemEstudoResposta criar(@Valid @RequestBody CriarItemEstudoRequisicao requisicao) {
    return ItemEstudoResposta.de(
        servico.criar(
            new NovoItemDeEstudo(
                requisicao.titulo(),
                requisicao.estimativaMinutos(),
                requisicao.referenciaUrl(),
                requisicao.proximaRevisao())));
  }

  @GetMapping("/{id}")
  @Operation(operationId = "obterEstudo", summary = "Obtém um item de estudo da fila")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Item de estudo",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ItemEstudoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Acesso negado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "404",
        description = "Item não encontrado ou removido",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public ItemEstudoResposta obter(@PathVariable UUID id) {
    return ItemEstudoResposta.de(servico.obter(id));
  }

  @PostMapping("/{id}/mover")
  @Operation(
      operationId = "moverEstudo",
      summary = "Move o item uma posição para cima ou para baixo e devolve a fila atualizada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Fila reordenada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = EstudosResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Direção ou id inválidos",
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
        description = "Item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Item já está no início/fim da fila ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public EstudosResposta mover(
      @PathVariable UUID id, @Valid @RequestBody MoverItemEstudoRequisicao requisicao) {
    return EstudosResposta.de(servico.mover(id, DirecaoMovimento.deValor(requisicao.direcao())));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(
      operationId = "removerEstudo",
      summary = "Remove o item da fila (soft delete; Desfazer restaura pelo endpoint próprio)")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Item removido da fila"),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Há sessão de estudo em andamento neste item",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public void remover(@PathVariable UUID id) {
    servico.remover(id);
  }

  @PostMapping("/{id}/restaurar")
  @Operation(
      operationId = "restaurarEstudo",
      summary = "Restaura um item removido sem sessões (Desfazer)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Item restaurado",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ItemEstudoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item não encontrado",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Item com sessões registradas não pode ser restaurado ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public ItemEstudoResposta restaurar(@PathVariable UUID id) {
    return ItemEstudoResposta.de(servico.restaurar(id));
  }

  @PostMapping("/{id}/concluir")
  @Operation(
      operationId = "concluirEstudo",
      summary = "Marca o item como concluído e conclui a tarefa compartilhada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Item concluído",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ItemEstudoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item ou tarefa não encontrados",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Há foco aberto neste item ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public ItemEstudoResposta concluir(@PathVariable UUID id) {
    return ItemEstudoResposta.de(servico.concluir(id));
  }

  @PostMapping("/{id}/reabrir")
  @Operation(
      operationId = "reabrirEstudo",
      summary = "Reabre um item concluído e a tarefa compartilhada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Item reaberto na fila",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ItemEstudoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item ou tarefa não encontrados",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public ItemEstudoResposta reabrir(@PathVariable UUID id) {
    return ItemEstudoResposta.de(servico.reabrir(id));
  }

  @PostMapping("/{id}/sessao/iniciar")
  @Operation(
      operationId = "iniciarSessaoEstudo",
      summary = "Inicia (ou reutiliza) o foco de tasks para esta tarefa compartilhada")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão de estudo ativa/pausada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoEstudoEmAndamentoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item ou tarefa não encontrados",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Já existe foco em outra tarefa/item, item concluído ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoEstudoEmAndamentoResposta iniciarSessao(@PathVariable UUID id) {
    return SessaoEstudoEmAndamentoResposta.de(servico.iniciarSessao(id));
  }

  @PostMapping("/{id}/sessao/{sessaoFocoId}/pausar")
  @Operation(
      operationId = "pausarSessaoEstudo",
      summary = "Pausa a sessão de foco do item (idempotente se já pausada)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão pausada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoEstudoEmAndamentoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item ou sessão de foco não encontrados",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Sessão já encerrada ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoEstudoEmAndamentoResposta pausarSessao(
      @PathVariable UUID id, @PathVariable UUID sessaoFocoId) {
    return SessaoEstudoEmAndamentoResposta.de(servico.pausarSessao(id, sessaoFocoId));
  }

  @PostMapping("/{id}/sessao/{sessaoFocoId}/retomar")
  @Operation(
      operationId = "retomarSessaoEstudo",
      summary = "Retoma a sessão de foco pausada do item (idempotente se já ativa)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão retomada",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoEstudoEmAndamentoResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Id com formato inválido",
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
        description = "Item ou sessão de foco não encontrados",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Sessão já encerrada ou conflito de versão",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoEstudoEmAndamentoResposta retomarSessao(
      @PathVariable UUID id, @PathVariable UUID sessaoFocoId) {
    return SessaoEstudoEmAndamentoResposta.de(servico.retomarSessao(id, sessaoFocoId));
  }

  @PostMapping("/{id}/sessao/{sessaoFocoId}/encerrar")
  @Operation(
      operationId = "encerrarSessaoEstudo",
      summary =
          "Encerra a sessão, registra o tempo líquido de tasks e aplica a revisão opcional"
              + " (idempotente pela sessão de foco)")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Sessão encerrada e item atualizado",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = SessaoEstudoEncerradaResposta.class))),
    @ApiResponse(
        responseCode = "400",
        description =
            "Id/corpo inválidos, decisão/dificuldade inválidas ou sessão com menos de 1 minuto",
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
        description = "Item ou sessão de foco não encontrados",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "409",
        description = "Sessão pertence a outro item ou conflito de versão/registro",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public SessaoEstudoEncerradaResposta encerrarSessao(
      @PathVariable UUID id,
      @PathVariable UUID sessaoFocoId,
      @Valid @RequestBody(required = false) @Nullable EncerrarSessaoEstudoRequisicao requisicao) {
    RevisaoDeEncerramento revisao =
        requisicao == null
            ? RevisaoDeEncerramento.padrao()
            : new RevisaoDeEncerramento(
                DecisaoConclusao.deValor(requisicao.decisaoConclusao()),
                Dificuldade.deValor(requisicao.dificuldade()),
                requisicao.proximaRevisao());
    return SessaoEstudoEncerradaResposta.de(servico.encerrarSessao(id, sessaoFocoId, revisao));
  }
}
