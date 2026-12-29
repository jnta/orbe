package dev.jnta.orbe.tasks.adapter.in;

import dev.jnta.orbe.shared.adapter.in.ConfiguracaoOpenApi;
import dev.jnta.orbe.tasks.adapter.in.dto.IniciarFocoRequisicao;
import dev.jnta.orbe.tasks.adapter.in.dto.SessaoAtivaResposta;
import dev.jnta.orbe.tasks.adapter.in.dto.SessaoFocoResposta;
import dev.jnta.orbe.tasks.adapter.in.dto.SessaoHistoricoResposta;
import dev.jnta.orbe.tasks.application.ServicoFoco;
import io.swagger.v3.oas.annotations.Operation;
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
  public SessaoAtivaResposta ativa() {
    return servico.ativa().map(SessaoAtivaResposta::de).orElseGet(SessaoAtivaResposta::vazia);
  }

  @PostMapping("/iniciar")
  @Operation(summary = "Inicia foco em uma tarefa (idempotente para a mesma tarefa)")
  public SessaoFocoResposta iniciar(@Valid @RequestBody IniciarFocoRequisicao requisicao) {
    return SessaoFocoResposta.de(servico.iniciar(requisicao.tarefaId()));
  }

  @PostMapping("/{id}/pausar")
  @Operation(summary = "Pausa a sessão de foco")
  public SessaoFocoResposta pausar(@PathVariable UUID id) {
    return SessaoFocoResposta.de(servico.pausar(id));
  }

  @PostMapping("/{id}/retomar")
  @Operation(summary = "Retoma a sessão de foco pausada")
  public SessaoFocoResposta retomar(@PathVariable UUID id) {
    return SessaoFocoResposta.de(servico.retomar(id));
  }

  @PostMapping("/{id}/encerrar")
  @Operation(summary = "Encerra a sessão de foco (idempotente; não conclui a tarefa)")
  public SessaoFocoResposta encerrar(@PathVariable UUID id) {
    return SessaoFocoResposta.de(servico.encerrar(id));
  }

  @GetMapping("/historico")
  @Operation(summary = "Lista sessões encerradas com a duração trabalhada")
  public List<SessaoHistoricoResposta> historico() {
    return servico.historico().stream().map(SessaoHistoricoResposta::de).toList();
  }
}
