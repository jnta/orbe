package dev.jnta.orbe.identity.adapter.out;

import dev.jnta.orbe.identity.application.port.out.UsuarioRepositorio;
import dev.jnta.orbe.identity.domain.Usuario;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcUsuarioRepositorio implements UsuarioRepositorio {

  private final JdbcClient jdbc;

  public JdbcUsuarioRepositorio(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<Usuario> buscarPorUsername(String username) {
    return jdbc.sql(
            """
            SELECT id, username, senha_hash, criado_em
              FROM identity_usuarios
             WHERE username = :username
            """)
        .param("username", username)
        .query(JdbcUsuarioRepositorio::mapear)
        .optional();
  }

  @Override
  public void salvar(Usuario usuario) {
    jdbc.sql(
            """
            INSERT INTO identity_usuarios (id, username, senha_hash, criado_em)
            VALUES (:id, :username, :senhaHash, :criadoEm)
            """)
        .param("id", usuario.id())
        .param("username", usuario.username())
        .param("senhaHash", usuario.senhaHash())
        .param(
            "criadoEm",
            OffsetDateTime.ofInstant(usuario.criadoEm(), ZoneOffset.UTC),
            Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  private static Usuario mapear(ResultSet rs, int linha) throws SQLException {
    OffsetDateTime criadoEm = rs.getObject("criado_em", OffsetDateTime.class);
    if (criadoEm == null) {
      throw new SQLException("Coluna obrigatória nula: criado_em");
    }
    return new Usuario(
        rs.getObject("id", UUID.class),
        rs.getString("username"),
        rs.getString("senha_hash"),
        criadoEm.toInstant());
  }
}
