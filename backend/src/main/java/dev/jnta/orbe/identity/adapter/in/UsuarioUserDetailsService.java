package dev.jnta.orbe.identity.adapter.in;

import dev.jnta.orbe.identity.application.port.out.UsuarioRepositorio;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioUserDetailsService implements UserDetailsService {

  private final UsuarioRepositorio usuarios;

  public UsuarioUserDetailsService(UsuarioRepositorio usuarios) {
    this.usuarios = usuarios;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    return usuarios
        .buscarPorUsername(username.trim())
        .map(usuario ->
            User.withUsername(usuario.username())
                .password(usuario.senhaHash())
                .roles("USUARIO")
                .build())
        .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));
  }
}
