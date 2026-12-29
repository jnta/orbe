package dev.jnta.orbe.identity.application;

import dev.jnta.orbe.identity.application.port.out.UsuarioRepositorio;
import dev.jnta.orbe.identity.domain.Usuario;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provisiona o usuário único a partir de configuração/ambiente (ORBE_SEED_USERNAME e
 * ORBE_SEED_PASSWORD). Nenhuma credencial padrão é versionada: sem as duas variáveis, o seed não
 * roda e o app avisa no log.
 */
@Component
public class ProvisionadorDeUsuario implements ApplicationRunner {

  private static final Logger LOG = LoggerFactory.getLogger(ProvisionadorDeUsuario.class);

  private final UsuarioRepositorio usuarios;
  private final PasswordEncoder codificador;
  private final PropriedadesDeSeed seed;
  private final Clock relogio;

  public ProvisionadorDeUsuario(
      UsuarioRepositorio usuarios,
      PasswordEncoder codificador,
      PropriedadesDeSeed seed,
      Clock relogio) {
    this.usuarios = usuarios;
    this.codificador = codificador;
    this.seed = seed;
    this.relogio = relogio;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    String username = seed.username() == null ? "" : seed.username().trim();
    String password = seed.password() == null ? "" : seed.password();
    if (username.isEmpty() || password.isEmpty()) {
      LOG.warn(
          "Seed de usuário não configurado (defina ORBE_SEED_USERNAME e ORBE_SEED_PASSWORD);"
              + " login local indisponível até provisionar.");
      return;
    }
    if (usuarios.buscarPorUsername(username).isPresent()) {
      return;
    }
    Usuario usuario =
        new Usuario(UUID.randomUUID(), username, codificador.encode(password), relogio.instant());
    usuarios.salvar(usuario);
    LOG.info("Usuário local provisionado: {}", username);
  }
}
