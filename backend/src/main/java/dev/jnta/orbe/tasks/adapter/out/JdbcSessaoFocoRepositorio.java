package dev.jnta.orbe.tasks.adapter.out;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.application.port.out.SessaoFocoRepositorio;
import dev.jnta.orbe.tasks.domain.IntervaloSessao;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusSessao;
import dev.jnta.orbe.tasks.domain.TipoIntervalo;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcSessaoFocoRepositorio implements SessaoFocoRepositorio {

  private static final String COLUNAS_SESSAO =
      "id, tarefa_id, status, iniciada_em, encerrada_em, versao";

  private final JdbcClient jdbc;

  public JdbcSessaoFocoRepositorio(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void inserir(SessaoFoco sessao) {
    try {
      jdbc.sql(
              """
              INSERT INTO sessoes_foco (id, tarefa_id, status, iniciada_em, encerrada_em, versao)
              VALUES (:id, :tarefaId, :status, :iniciadaEm, :encerradaEm, :versao)
              """)
          .param("id", sessao.id())
          .param("tarefaId", sessao.tarefaId())
          .param("status", sessao.status().valor())
          .param("iniciadaEm", offset(sessao.iniciadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
          .param("encerradaEm", offsetNulo(sessao.encerradaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
          .param("versao", sessao.versao())
          .update();
    } catch (DuplicateKeyException ex) {
      throw ErroDeDominio.conflito("Já existe uma sessão de foco em andamento.");
    }
    inserirIntervalos(sessao.id(), sessao.intervalos());
  }

  @Override
  public void atualizar(SessaoFoco sessao, long versaoEsperada) {
    int linhas =
        jdbc.sql(
                """
                UPDATE sessoes_foco
                   SET status = :status,
                       encerrada_em = :encerradaEm,
                       versao = :versao
                 WHERE id = :id AND versao = :versaoEsperada
                """)
            .param("status", sessao.status().valor())
            .param("encerradaEm", offsetNulo(sessao.encerradaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("versao", sessao.versao())
            .param("id", sessao.id())
            .param("versaoEsperada", versaoEsperada)
            .update();
    if (linhas == 0) {
      throw ErroDeDominio.conflito(
          "A sessão de foco foi alterada por outra operação. Recarregue e tente novamente.");
    }
    jdbc.sql("DELETE FROM intervalos_sessao WHERE sessao_id = :sessaoId")
        .param("sessaoId", sessao.id())
        .update();
    inserirIntervalos(sessao.id(), sessao.intervalos());
  }

  @Override
  public Optional<SessaoFoco> buscarPorId(UUID id) {
    return buscarCabecalho("WHERE id = :id", "id", id);
  }

  @Override
  public Optional<SessaoFoco> buscarAberta() {
    return buscarCabecalho("WHERE status <> 'encerrada'", null, null);
  }

  @Override
  public List<SessaoFoco> listarEncerradas() {
    List<CabecalhoSessao> cabecalhos =
        jdbc.sql(
                "SELECT "
                    + COLUNAS_SESSAO
                    + " FROM sessoes_foco WHERE status = 'encerrada'"
                    + " ORDER BY encerrada_em DESC, iniciada_em DESC, id ASC")
            .query(JdbcSessaoFocoRepositorio::mapearCabecalho)
            .list();
    return cabecalhos.stream().map(this::montar).toList();
  }

  @Override
  public List<SessaoFoco> listarEncerradasPorTarefa(UUID tarefaId) {
    List<CabecalhoSessao> cabecalhos =
        jdbc.sql(
                "SELECT "
                    + COLUNAS_SESSAO
                    + " FROM sessoes_foco WHERE status = 'encerrada' AND tarefa_id = :tarefaId"
                    + " ORDER BY encerrada_em ASC, iniciada_em ASC, id ASC")
            .param("tarefaId", tarefaId)
            .query(JdbcSessaoFocoRepositorio::mapearCabecalho)
            .list();
    return cabecalhos.stream().map(this::montar).toList();
  }

  @Override
  public List<SessaoFoco> listarTodas() {
    List<CabecalhoSessao> cabecalhos =
        jdbc.sql("SELECT " + COLUNAS_SESSAO + " FROM sessoes_foco ORDER BY iniciada_em ASC, id ASC")
            .query(JdbcSessaoFocoRepositorio::mapearCabecalho)
            .list();
    return cabecalhos.stream().map(this::montar).toList();
  }

  private Optional<SessaoFoco> buscarCabecalho(
      String clausulaWhere, @Nullable String nomeParametro, @Nullable Object valorParametro) {
    String sql = "SELECT " + COLUNAS_SESSAO + " FROM sessoes_foco " + clausulaWhere;
    JdbcClient.StatementSpec consulta = jdbc.sql(sql);
    if (nomeParametro != null) {
      consulta = consulta.param(nomeParametro, valorParametro);
    }
    return consulta.query(JdbcSessaoFocoRepositorio::mapearCabecalho).optional().map(this::montar);
  }

  private SessaoFoco montar(CabecalhoSessao cabecalho) {
    List<IntervaloSessao> intervalos =
        jdbc.sql(
                """
                SELECT id, tipo, inicio_em, fim_em
                  FROM intervalos_sessao
                 WHERE sessao_id = :sessaoId
                 ORDER BY sequencia ASC
                """)
            .param("sessaoId", cabecalho.id())
            .query((rs, linha) ->
                new IntervaloSessao(
                    rs.getObject("id", UUID.class),
                    TipoIntervalo.deValor(rs.getString("tipo")),
                    lerInstant(rs, "inicio_em"),
                    lerInstantNulo(rs, "fim_em")))
            .list();
    return new SessaoFoco(
        cabecalho.id(),
        cabecalho.tarefaId(),
        cabecalho.status(),
        cabecalho.iniciadaEm(),
        cabecalho.encerradaEm(),
        intervalos,
        cabecalho.versao());
  }

  private void inserirIntervalos(UUID sessaoId, List<IntervaloSessao> intervalos) {
    for (int sequencia = 0; sequencia < intervalos.size(); sequencia++) {
      IntervaloSessao intervalo = intervalos.get(sequencia);
      jdbc.sql(
              """
              INSERT INTO intervalos_sessao (id, sessao_id, sequencia, tipo, inicio_em, fim_em)
              VALUES (:id, :sessaoId, :sequencia, :tipo, :inicioEm, :fimEm)
              """)
          .param("id", intervalo.id())
          .param("sessaoId", sessaoId)
          .param("sequencia", sequencia)
          .param("tipo", intervalo.tipo().valor())
          .param("inicioEm", offset(intervalo.inicioEm()), Types.TIMESTAMP_WITH_TIMEZONE)
          .param("fimEm", offsetNulo(intervalo.fimEm()), Types.TIMESTAMP_WITH_TIMEZONE)
          .update();
    }
  }

  private static CabecalhoSessao mapearCabecalho(ResultSet rs, int linha) throws SQLException {
    return new CabecalhoSessao(
        rs.getObject("id", UUID.class),
        rs.getObject("tarefa_id", UUID.class),
        StatusSessao.deValor(rs.getString("status")),
        lerInstant(rs, "iniciada_em"),
        lerInstantNulo(rs, "encerrada_em"),
        rs.getLong("versao"));
  }

  private static OffsetDateTime offset(Instant instante) {
    return OffsetDateTime.ofInstant(instante, ZoneOffset.UTC);
  }

  private static @Nullable OffsetDateTime offsetNulo(@Nullable Instant instante) {
    return instante == null ? null : offset(instante);
  }

  private static Instant lerInstant(ResultSet rs, String coluna) throws SQLException {
    OffsetDateTime valor = rs.getObject(coluna, OffsetDateTime.class);
    if (valor == null) {
      throw new SQLException("Coluna obrigatória nula: " + coluna);
    }
    return valor.toInstant();
  }

  private static @Nullable Instant lerInstantNulo(ResultSet rs, String coluna) throws SQLException {
    OffsetDateTime valor = rs.getObject(coluna, OffsetDateTime.class);
    return valor == null ? null : valor.toInstant();
  }

  private record CabecalhoSessao(
      UUID id,
      UUID tarefaId,
      StatusSessao status,
      Instant iniciadaEm,
      @Nullable Instant encerradaEm,
      long versao) {}
}
