package dev.jnta.orbe.today.adapter.out;

import dev.jnta.orbe.today.application.port.out.CompromissoRepositorio;
import dev.jnta.orbe.today.domain.Compromisso;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCompromissoRepositorio implements CompromissoRepositorio {

  private final JdbcClient jdbc;

  public JdbcCompromissoRepositorio(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void inserir(Compromisso compromisso) {
    jdbc.sql(
            """
            INSERT INTO today_compromissos (id, titulo, dia, inicio, fim, criado_em)
            VALUES (:id, :titulo, :dia, :inicio, :fim, :criadoEm)
            """)
        .param("id", compromisso.id())
        .param("titulo", compromisso.titulo())
        .param("dia", compromisso.dia(), Types.DATE)
        .param("inicio", compromisso.inicio(), Types.TIME)
        .param("fim", compromisso.fim(), Types.TIME)
        .param("criadoEm", offset(compromisso.criadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  @Override
  public List<Compromisso> listarPorDia(LocalDate dia) {
    return jdbc.sql(
            """
            SELECT id, titulo, dia, inicio, fim, criado_em
              FROM today_compromissos
             WHERE dia = :dia
             ORDER BY inicio ASC, criado_em ASC, id ASC
            """)
        .param("dia", dia, Types.DATE)
        .query(JdbcCompromissoRepositorio::mapear)
        .list();
  }

  @Override
  public boolean remover(UUID id) {
    return jdbc.sql("DELETE FROM today_compromissos WHERE id = :id").param("id", id).update() > 0;
  }

  private static Compromisso mapear(ResultSet rs, int linha) throws SQLException {
    return new Compromisso(
        rs.getObject("id", UUID.class),
        rs.getString("titulo"),
        rs.getObject("dia", LocalDate.class),
        rs.getObject("inicio", LocalTime.class),
        lerHoraNula(rs, "fim"),
        lerInstant(rs, "criado_em"));
  }

  private static OffsetDateTime offset(Instant instante) {
    return OffsetDateTime.ofInstant(instante, ZoneOffset.UTC);
  }

  private static Instant lerInstant(ResultSet rs, String coluna) throws SQLException {
    OffsetDateTime valor = rs.getObject(coluna, OffsetDateTime.class);
    if (valor == null) {
      throw new SQLException("Coluna obrigatória nula: " + coluna);
    }
    return valor.toInstant();
  }

  private static @Nullable LocalTime lerHoraNula(ResultSet rs, String coluna) throws SQLException {
    return rs.getObject(coluna, LocalTime.class);
  }
}
