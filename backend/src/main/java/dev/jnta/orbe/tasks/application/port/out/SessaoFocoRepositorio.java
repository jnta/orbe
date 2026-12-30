package dev.jnta.orbe.tasks.application.port.out;

import dev.jnta.orbe.tasks.domain.SessaoFoco;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessaoFocoRepositorio {

  void inserir(SessaoFoco sessao);

  void atualizar(SessaoFoco sessao, long versaoEsperada);

  Optional<SessaoFoco> buscarPorId(UUID id);

  Optional<SessaoFoco> buscarAberta();

  List<SessaoFoco> listarEncerradas();

  List<SessaoFoco> listarEncerradasPorTarefa(UUID tarefaId);

  List<SessaoFoco> listarTodas();
}
