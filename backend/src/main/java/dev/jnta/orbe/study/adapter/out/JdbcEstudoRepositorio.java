package dev.jnta.orbe.study.adapter.out;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.study.application.port.out.EstudoRepositorio;
import dev.jnta.orbe.study.domain.DecisaoConclusao;
import dev.jnta.orbe.study.domain.Dificuldade;
import dev.jnta.orbe.study.domain.ItemEstudo;
import dev.jnta.orbe.study.domain.SessaoEstudo;
import dev.jnta.orbe.study.domain.StatusItemEstudo;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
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
public class JdbcEstudoRepositorio implements EstudoRepositorio {

  private static final long CHAVE_LOCK_FILA = 0x4F52424553545544L;
  private static final String COLUNAS_ITEM =
      "id, tarefa_id, titulo, estimativa_minutos, referencia_url, posicao, status,"
          + " proxima_revisao, criado_em, atualizado_em, versao, removido_em";

  private final JdbcClient jdbc;

  public JdbcEstudoRepositorio(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void bloquearFila() {
    jdbc.sql("SELECT pg_advisory_xact_lock(:chave)")
        .param("chave", CHAVE_LOCK_FILA)
        .query((rs, linha) -> Boolean.TRUE)
        .single();
  }

  @Override
  public Optional<ItemEstudo> buscarPorId(UUID id) {
    return jdbc.sql("SELECT " + COLUNAS_ITEM + " FROM study_itens WHERE id = :id")
        .param("id", id)
        .query(JdbcEstudoRepositorio::mapearItem)
        .optional();
  }

  @Override
  public Optional<ItemEstudo> buscarPorIdParaAtualizar(UUID id) {
    return jdbc.sql("SELECT " + COLUNAS_ITEM + " FROM study_itens WHERE id = :id FOR UPDATE")
        .param("id", id)
        .query(JdbcEstudoRepositorio::mapearItem)
        .optional();
  }

  @Override
  public Optional<ItemEstudo> buscarAtivoPorTarefaId(UUID tarefaId) {
    return jdbc.sql(
            "SELECT "
                + COLUNAS_ITEM
                + " FROM study_itens WHERE tarefa_id = :tarefaId AND removido_em IS NULL")
        .param("tarefaId", tarefaId)
        .query(JdbcEstudoRepositorio::mapearItem)
        .optional();
  }

  @Override
  public List<ItemEstudo> listarAtivosOrdenados() {
    return jdbc.sql(
            "SELECT "
                + COLUNAS_ITEM
                + " FROM study_itens WHERE removido_em IS NULL"
                + " ORDER BY posicao ASC, criado_em ASC, id ASC")
        .query(JdbcEstudoRepositorio::mapearItem)
        .list();
  }

  @Override
  public Optional<ItemEstudo> buscarAtivoPorTituloSemelhante(String titulo) {
    return jdbc.sql(
            "SELECT "
                + COLUNAS_ITEM
                + " FROM study_itens"
                + " WHERE removido_em IS NULL AND lower(btrim(titulo)) = lower(btrim(:titulo))"
                + " ORDER BY posicao ASC, criado_em ASC, id ASC LIMIT 1")
        .param("titulo", titulo)
        .query(JdbcEstudoRepositorio::mapearItem)
        .optional();
  }

  @Override
  public int proximaPosicao() {
    Integer proxima =
        jdbc.sql("SELECT COALESCE(MAX(posicao), -1) + 1 FROM study_itens")
            .query(Integer.class)
            .single();
    return proxima;
  }

  @Override
  public void inserir(ItemEstudo item) {
    jdbc.sql(
            """
            INSERT INTO study_itens
                (id, tarefa_id, titulo, estimativa_minutos, referencia_url, posicao, status,
                 proxima_revisao, criado_em, atualizado_em, versao, removido_em)
            VALUES
                (:id, :tarefaId, :titulo, :estimativaMinutos, :referenciaUrl, :posicao, :status,
                 :proximaRevisao, :criadoEm, :atualizadoEm, :versao, :removidoEm)
            """)
        .param("id", item.id())
        .param("tarefaId", item.tarefaId())
        .param("titulo", item.titulo())
        .param("estimativaMinutos", item.estimativaMinutos(), Types.INTEGER)
        .param("referenciaUrl", item.referenciaUrl(), Types.VARCHAR)
        .param("posicao", item.posicao())
        .param("status", item.status().valor())
        .param("proximaRevisao", item.proximaRevisao(), Types.DATE)
        .param("criadoEm", offset(item.criadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("atualizadoEm", offset(item.atualizadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("versao", item.versao())
        .param("removidoEm", offsetNulo(item.removidoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  @Override
  public void atualizar(ItemEstudo item, long versaoEsperada) {
    int linhas =
        jdbc.sql(
                """
                UPDATE study_itens
                   SET titulo = :titulo,
                       estimativa_minutos = :estimativaMinutos,
                       referencia_url = :referenciaUrl,
                       posicao = :posicao,
                       status = :status,
                       proxima_revisao = :proximaRevisao,
                       atualizado_em = :atualizadoEm,
                       versao = :versao,
                       removido_em = :removidoEm
                 WHERE id = :id AND versao = :versaoEsperada
                """)
            .param("titulo", item.titulo())
            .param("estimativaMinutos", item.estimativaMinutos(), Types.INTEGER)
            .param("referenciaUrl", item.referenciaUrl(), Types.VARCHAR)
            .param("posicao", item.posicao())
            .param("status", item.status().valor())
            .param("proximaRevisao", item.proximaRevisao(), Types.DATE)
            .param("atualizadoEm", offset(item.atualizadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("versao", item.versao())
            .param("removidoEm", offsetNulo(item.removidoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("id", item.id())
            .param("versaoEsperada", versaoEsperada)
            .update();
    if (linhas == 0) {
      throw ErroDeDominio.conflito(
          "O item de estudo foi alterado por outra operação. Recarregue e tente novamente.");
    }
  }

  @Override
  public void inserirSessao(SessaoEstudo sessao) {
    try {
      jdbc.sql(
              """
              INSERT INTO study_sessoes
                  (id, item_id, sessao_foco_id, decisao_conclusao, dificuldade, criada_em)
              VALUES (:id, :itemId, :sessaoFocoId, :decisaoConclusao, :dificuldade, :criadaEm)
              """)
          .param("id", sessao.id())
          .param("itemId", sessao.itemId())
          .param("sessaoFocoId", sessao.sessaoFocoId())
          .param("decisaoConclusao", sessao.decisaoConclusao().valor())
          .param("dificuldade", dificuldadeValor(sessao.dificuldade()), Types.VARCHAR)
          .param("criadaEm", offset(sessao.criadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
          .update();
    } catch (DuplicateKeyException erro) {
      throw ErroDeDominio.conflito("A sessão de foco já foi registrada em um item de estudo.");
    }
  }

  @Override
  public Optional<SessaoEstudo> buscarSessaoPorFoco(UUID sessaoFocoId) {
    return jdbc.sql(
            """
            SELECT id, item_id, sessao_foco_id, decisao_conclusao, dificuldade, criada_em
              FROM study_sessoes
             WHERE sessao_foco_id = :sessaoFocoId
            """)
        .param("sessaoFocoId", sessaoFocoId)
        .query(JdbcEstudoRepositorio::mapearSessao)
        .optional();
  }

  @Override
  public List<SessaoEstudo> listarSessoes(UUID itemId) {
    return jdbc.sql(
            """
            SELECT id, item_id, sessao_foco_id, decisao_conclusao, dificuldade, criada_em
              FROM study_sessoes
             WHERE item_id = :itemId
             ORDER BY criada_em ASC, id ASC
            """)
        .param("itemId", itemId)
        .query(JdbcEstudoRepositorio::mapearSessao)
        .list();
  }

  @Override
  public void removerSessoes(UUID itemId) {
    jdbc.sql("DELETE FROM study_sessoes WHERE item_id = :itemId").param("itemId", itemId).update();
  }

  private static ItemEstudo mapearItem(ResultSet rs, int linha) throws SQLException {
    Integer estimativa = rs.getObject("estimativa_minutos", Integer.class);
    return new ItemEstudo(
        rs.getObject("id", UUID.class),
        rs.getObject("tarefa_id", UUID.class),
        rs.getString("titulo"),
        estimativa,
        rs.getString("referencia_url"),
        rs.getInt("posicao"),
        StatusItemEstudo.deValor(rs.getString("status")),
        rs.getObject("proxima_revisao", LocalDate.class),
        lerInstant(rs, "criado_em"),
        lerInstant(rs, "atualizado_em"),
        rs.getLong("versao"),
        lerInstantNulo(rs, "removido_em"));
  }

  private static SessaoEstudo mapearSessao(ResultSet rs, int linha) throws SQLException {
    return new SessaoEstudo(
        rs.getObject("id", UUID.class),
        rs.getObject("item_id", UUID.class),
        rs.getObject("sessao_foco_id", UUID.class),
        DecisaoConclusao.deValor(rs.getString("decisao_conclusao")),
        Dificuldade.deValor(rs.getString("dificuldade")),
        lerInstant(rs, "criada_em"));
  }

  private static @Nullable String dificuldadeValor(@Nullable Dificuldade dificuldade) {
    return dificuldade == null ? null : dificuldade.valor();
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
}
