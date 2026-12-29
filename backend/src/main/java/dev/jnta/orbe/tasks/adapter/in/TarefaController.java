package dev.jnta.orbe.tasks.adapter.in;

import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.tasks.adapter.in.dto.CriarTarefaRequisicao;
import dev.jnta.orbe.tasks.adapter.in.dto.TarefaResposta;
import dev.jnta.orbe.tasks.application.ServicoTarefas;
import io.swagger.v3.oas.annotations.Operation;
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
  public List<TarefaResposta> listar() {
    return servico.listar().stream().map(TarefaResposta::de).toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(summary = "Cria uma tarefa aberta")
  public TarefaResposta criar(@Valid @RequestBody CriarTarefaRequisicao requisicao) {
    return TarefaResposta.de(servico.criar(requisicao.titulo()));
  }

  @PostMapping("/{id}/concluir")
  @Operation(summary = "Conclui uma tarefa (idempotente; exige foco encerrado)")
  public TarefaResposta concluir(@PathVariable UUID id) {
    return TarefaResposta.de(servico.concluir(id));
  }
}
