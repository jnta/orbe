package dev.jnta.orbe.identity.application.port.out;

import dev.jnta.orbe.identity.domain.Usuario;
import java.util.Optional;

public interface UsuarioRepositorio {

  Optional<Usuario> buscarPorUsername(String username);

  void salvar(Usuario usuario);
}
