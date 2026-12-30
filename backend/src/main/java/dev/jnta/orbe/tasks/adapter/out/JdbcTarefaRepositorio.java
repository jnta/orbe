package dev.jnta.orbe.tasks.adapter.out;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.application.port.out.TarefaRepositorio;
import dev.jnta.orbe.tasks.domain.StatusTarefa;
import dev.jnta.orbe.tasks.domain.Tarefa;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcTarefaRepositorio implements TarefaRepositorio {

  private final JdbcClient jdbc;

  public JdbcTarefaRepositorio(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void inserir(Tarefa tarefa) {
    jdbc.sql(
            """
            INSERT INTO tarefas (id, titulo, status, criada_em, atualizada_em, versao)
            VALUES (:id, :titulo, :status, :criadaEm, :atualizadaEm, :versao)
            """)
        .param("id", tarefa.id())
        .param("titulo", tarefa.titulo())
        .param("status", tarefa.status().valor())
        .param("criadaEm", offset(tarefa.criadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("atualizadaEm", offset(tarefa.atualizadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("versao", tarefa.versao())
        .update();
  }

  @Override
  public void atualizar(Tarefa tarefa, long versaoEsperada) {
    int linhas =
        jdbc.sql(
                """
                UPDATE tarefas
                   SET titulo = :titulo,
                       status = :status,
                       atualizada_em = :atualizadaEm,
                       versao = :versao
                 WHERE id = :id AND versao = :versaoEsperada
                """)
            .param("titulo", tarefa.titulo())
            .param("status", tarefa.status().valor())
            .param("atualizadaEm", offset(tarefa.atualizadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("versao", tarefa.versao())
            .param("id", tarefa.id())
            .param("versaoEsperada", versaoEsperada)
            .update();
    if (linhas == 0) {
      throw ErroDeDominio.conflito(
          "A tarefa foi alterada por outra operação. Recarregue e tente novamente.");
    }
  }

  @Override
  public Optional<Tarefa> buscarPorId(UUID id) {
    return jdbc.sql(
            """
            SELECT id, titulo, status, criada_em, atualizada_em, versao
              FROM tarefas
             WHERE id = :id
            """)
        .param("id", id)
        .query(JdbcTarefaRepositorio::mapear)
        .optional();
  }

  @Override
  public Optional<Tarefa> buscarAbertaMaisAntiga() {
    return jdbc.sql(
            """
            SELECT id, titulo, status, criada_em, atualizada_em, versao
              FROM tarefas
             WHERE status = 'aberta'
             ORDER BY criada_em ASC, id ASC
             LIMIT 1
            """)
        .query(JdbcTarefaRepositorio::mapear)
        .optional();
  }

  @Override
  public List<Tarefa> listar() {
    return jdbc.sql(
            """
            SELECT id, titulo, status, criada_em, atualizada_em, versao
              FROM tarefas
             ORDER BY criada_em DESC, id ASC
            """)
        .query(JdbcTarefaRepositorio::mapear)
        .list();
  }

  @Override
  public int contarConcluidasEntre(Instant inicioInclusivo, Instant fimExclusivo) {
    Integer total =
        jdbc.sql(
                """
                SELECT count(*)
                  FROM tarefas
                 WHERE status = 'concluida'
                   AND atualizada_em >= :inicio
                   AND atualizada_em < :fim
                """)
            .param("inicio", offset(inicioInclusivo), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("fim", offset(fimExclusivo), Types.TIMESTAMP_WITH_TIMEZONE)
            .query(Integer.class)
            .single();
    return total;
  }

  @Override
  public Optional<Tarefa> buscarPorTituloIgnorandoCaixa(String titulo) {
    return jdbc.sql(
            """
            SELECT id, titulo, status, criada_em, atualizada_em, versao
              FROM tarefas
             WHERE lower(btrim(titulo)) = lower(btrim(:titulo))
             ORDER BY criada_em ASC, id ASC
             LIMIT 1
            """)
        .param("titulo", titulo)
        .query(JdbcTarefaRepositorio::mapear)
        .optional();
  }

  private static Tarefa mapear(ResultSet rs, int linha) throws SQLException {
    return new Tarefa(
        rs.getObject("id", UUID.class),
        rs.getString("titulo"),
        StatusTarefa.deValor(rs.getString("status")),
        lerInstant(rs, "criada_em"),
        lerInstant(rs, "atualizada_em"),
        rs.getLong("versao"));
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
}
