package dev.jnta.orbe.capture.adapter.out;

import dev.jnta.orbe.capture.application.port.out.CapturaRepositorio;
import dev.jnta.orbe.capture.domain.Captura;
import dev.jnta.orbe.capture.domain.ConfirmacaoDeCaptura;
import dev.jnta.orbe.capture.domain.ItemCriado;
import dev.jnta.orbe.capture.domain.ItemDeCaptura;
import dev.jnta.orbe.capture.domain.StatusCaptura;
import dev.jnta.orbe.capture.domain.TipoItemCaptura;
import dev.jnta.orbe.shared.ErroDeDominio;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCapturaRepositorio implements CapturaRepositorio {

  private static final long CHAVE_LOCK_CRIACAO = 0x4F52424543415041L;

  private final JdbcClient jdbc;

  public JdbcCapturaRepositorio(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<Captura> buscarPorId(UUID id) {
    return jdbc.sql(
            """
            SELECT id, chave_idempotencia, texto_original, status, criada_em, atualizada_em
              FROM capture_capturas
             WHERE id = :id
            """)
        .param("id", id)
        .query(JdbcCapturaRepositorio::mapearCaptura)
        .optional();
  }

  @Override
  public void bloquearCriacao() {
    jdbc.sql("SELECT pg_advisory_xact_lock(:chave)")
        .param("chave", CHAVE_LOCK_CRIACAO)
        .query((rs, linha) -> Boolean.TRUE)
        .single();
  }

  @Override
  public Optional<Captura> buscarPorIdParaAtualizar(UUID id) {
    return jdbc.sql(
            """
            SELECT id, chave_idempotencia, texto_original, status, criada_em, atualizada_em
              FROM capture_capturas
             WHERE id = :id
             FOR UPDATE
            """)
        .param("id", id)
        .query(JdbcCapturaRepositorio::mapearCaptura)
        .optional();
  }

  @Override
  public Optional<Captura> buscarPorChaveIdempotencia(String chaveIdempotencia) {
    return jdbc.sql(
            """
            SELECT id, chave_idempotencia, texto_original, status, criada_em, atualizada_em
              FROM capture_capturas
             WHERE chave_idempotencia = :chave
            """)
        .param("chave", chaveIdempotencia)
        .query(JdbcCapturaRepositorio::mapearCaptura)
        .optional();
  }

  @Override
  public Optional<Captura> buscarAberta() {
    return jdbc.sql(
            """
            SELECT id, chave_idempotencia, texto_original, status, criada_em, atualizada_em
              FROM capture_capturas
             WHERE status = 'aberta'
             ORDER BY criada_em ASC, id ASC
             LIMIT 1
            """)
        .query(JdbcCapturaRepositorio::mapearCaptura)
        .optional();
  }

  @Override
  public void inserir(Captura captura) {
    jdbc.sql(
            """
            INSERT INTO capture_capturas
                (id, chave_idempotencia, texto_original, status, criada_em, atualizada_em)
            VALUES (:id, :chave, :texto, :status, :criadaEm, :atualizadaEm)
            """)
        .param("id", captura.id())
        .param("chave", captura.chaveIdempotencia())
        .param("texto", captura.textoOriginal())
        .param("status", captura.status().valor())
        .param("criadaEm", offset(captura.criadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("atualizadaEm", offset(captura.atualizadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  @Override
  public void atualizar(Captura captura) {
    int linhas =
        jdbc.sql(
                """
                UPDATE capture_capturas
                   SET status = :status,
                       atualizada_em = :atualizadaEm
                 WHERE id = :id
                """)
            .param("status", captura.status().valor())
            .param("atualizadaEm", offset(captura.atualizadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("id", captura.id())
            .update();
    if (linhas == 0) {
      throw ErroDeDominio.conflito(
          "A captura foi alterada por outra operação. Recarregue e tente novamente.");
    }
  }

  @Override
  public boolean remover(UUID id) {
    return jdbc.sql("DELETE FROM capture_capturas WHERE id = :id").param("id", id).update() > 0;
  }

  @Override
  public List<ItemDeCaptura> listarItens(UUID capturaId) {
    return jdbc.sql(
            """
            SELECT id, captura_id, ordem, trecho, tipo, titulo, estimativa_minutos,
                   referencia_url, origem_ambigua, ambiguidade_resolvida, forcar_novo,
                   criado_em, atualizado_em
              FROM capture_itens
             WHERE captura_id = :capturaId
             ORDER BY ordem ASC, id ASC
            """)
        .param("capturaId", capturaId)
        .query(JdbcCapturaRepositorio::mapearItem)
        .list();
  }

  @Override
  public Optional<ItemDeCaptura> buscarItem(UUID capturaId, UUID itemId) {
    return jdbc.sql(
            """
            SELECT id, captura_id, ordem, trecho, tipo, titulo, estimativa_minutos,
                   referencia_url, origem_ambigua, ambiguidade_resolvida, forcar_novo,
                   criado_em, atualizado_em
              FROM capture_itens
             WHERE captura_id = :capturaId AND id = :itemId
            """)
        .param("capturaId", capturaId)
        .param("itemId", itemId)
        .query(JdbcCapturaRepositorio::mapearItem)
        .optional();
  }

  @Override
  public void inserirItem(ItemDeCaptura item) {
    jdbc.sql(
            """
            INSERT INTO capture_itens
                (id, captura_id, ordem, trecho, tipo, titulo, estimativa_minutos,
                 referencia_url, origem_ambigua, ambiguidade_resolvida, forcar_novo,
                 criado_em, atualizado_em)
            VALUES (:id, :capturaId, :ordem, :trecho, :tipo, :titulo, :estimativaMinutos,
                    :referenciaUrl, :origemAmbigua, :ambiguidadeResolvida, :forcarNovo,
                    :criadoEm, :atualizadoEm)
            """)
        .param("id", item.id())
        .param("capturaId", item.capturaId())
        .param("ordem", item.ordem())
        .param("trecho", item.trecho())
        .param("tipo", item.tipo().valor())
        .param("titulo", item.titulo())
        .param("estimativaMinutos", item.estimativaMinutos(), Types.INTEGER)
        .param("referenciaUrl", item.referenciaUrl(), Types.VARCHAR)
        .param("origemAmbigua", item.origemAmbigua())
        .param("ambiguidadeResolvida", item.ambiguidadeResolvida())
        .param("forcarNovo", item.forcarNovo())
        .param("criadoEm", offset(item.criadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("atualizadoEm", offset(item.atualizadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  @Override
  public void atualizarItem(ItemDeCaptura item) {
    int linhas =
        jdbc.sql(
                """
                UPDATE capture_itens
                   SET tipo = :tipo,
                       titulo = :titulo,
                       estimativa_minutos = :estimativaMinutos,
                       referencia_url = :referenciaUrl,
                       origem_ambigua = :origemAmbigua,
                       ambiguidade_resolvida = :ambiguidadeResolvida,
                       forcar_novo = :forcarNovo,
                       atualizado_em = :atualizadoEm
                 WHERE id = :id AND captura_id = :capturaId
                """)
            .param("tipo", item.tipo().valor())
            .param("titulo", item.titulo())
            .param("estimativaMinutos", item.estimativaMinutos(), Types.INTEGER)
            .param("referenciaUrl", item.referenciaUrl(), Types.VARCHAR)
            .param("origemAmbigua", item.origemAmbigua())
            .param("ambiguidadeResolvida", item.ambiguidadeResolvida())
            .param("forcarNovo", item.forcarNovo())
            .param("atualizadoEm", offset(item.atualizadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
            .param("id", item.id())
            .param("capturaId", item.capturaId())
            .update();
    if (linhas == 0) {
      throw ErroDeDominio.conflito(
          "O item da captura foi alterado por outra operação. Recarregue e tente novamente.");
    }
  }

  @Override
  public boolean removerItem(UUID capturaId, UUID itemId) {
    return jdbc.sql("DELETE FROM capture_itens WHERE captura_id = :capturaId AND id = :itemId")
            .param("capturaId", capturaId)
            .param("itemId", itemId)
            .update()
        > 0;
  }

  @Override
  public void removerItens(UUID capturaId, Collection<UUID> ids) {
    for (UUID id : ids) {
      removerItem(capturaId, id);
    }
  }

  @Override
  public Optional<ConfirmacaoDeCaptura> buscarConfirmacao(String chaveIdempotencia) {
    return jdbc.sql(
            """
            SELECT chave_idempotencia, captura_id, criada_em
              FROM capture_confirmacoes
             WHERE chave_idempotencia = :chave
            """)
        .param("chave", chaveIdempotencia)
        .query((rs, linha) ->
            new ConfirmacaoDeCaptura(
                rs.getString("chave_idempotencia"),
                rs.getObject("captura_id", UUID.class),
                lerInstant(rs, "criada_em")))
        .optional();
  }

  @Override
  public void inserirConfirmacao(ConfirmacaoDeCaptura confirmacao) {
    jdbc.sql(
            """
            INSERT INTO capture_confirmacoes (chave_idempotencia, captura_id, criada_em)
            VALUES (:chave, :capturaId, :criadaEm)
            """)
        .param("chave", confirmacao.chaveIdempotencia())
        .param("capturaId", confirmacao.capturaId())
        .param("criadaEm", offset(confirmacao.criadaEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  @Override
  public List<ItemCriado> listarItensCriados(String chaveConfirmacao) {
    return jdbc.sql(
            """
            SELECT ordem, tipo, titulo, referencia_id, criado_em
              FROM capture_itens_criados
             WHERE chave_confirmacao = :chave
             ORDER BY ordem ASC
            """)
        .param("chave", chaveConfirmacao)
        .query((rs, linha) ->
            new ItemCriado(
                rs.getInt("ordem"),
                TipoItemCaptura.deValor(rs.getString("tipo")),
                rs.getString("titulo"),
                rs.getObject("referencia_id", UUID.class),
                lerInstant(rs, "criado_em")))
        .list();
  }

  @Override
  public void inserirItemCriado(String chaveConfirmacao, ItemCriado item) {
    jdbc.sql(
            """
            INSERT INTO capture_itens_criados
                (chave_confirmacao, ordem, tipo, titulo, referencia_id, criado_em)
            VALUES (:chave, :ordem, :tipo, :titulo, :referenciaId, :criadoEm)
            """)
        .param("chave", chaveConfirmacao)
        .param("ordem", item.ordem())
        .param("tipo", item.tipo().valor())
        .param("titulo", item.titulo())
        .param("referenciaId", item.referenciaId())
        .param("criadoEm", offset(item.criadoEm()), Types.TIMESTAMP_WITH_TIMEZONE)
        .update();
  }

  private static Captura mapearCaptura(ResultSet rs, int linha) throws SQLException {
    return new Captura(
        rs.getObject("id", UUID.class),
        rs.getString("chave_idempotencia"),
        rs.getString("texto_original"),
        StatusCaptura.deValor(rs.getString("status")),
        lerInstant(rs, "criada_em"),
        lerInstant(rs, "atualizada_em"));
  }

  private static ItemDeCaptura mapearItem(ResultSet rs, int linha) throws SQLException {
    @Nullable Integer estimativa = rs.getObject("estimativa_minutos", Integer.class);
    @Nullable String referenciaUrl = rs.getString("referencia_url");
    return new ItemDeCaptura(
        rs.getObject("id", UUID.class),
        rs.getObject("captura_id", UUID.class),
        rs.getInt("ordem"),
        rs.getString("trecho"),
        TipoItemCaptura.deValor(rs.getString("tipo")),
        rs.getString("titulo"),
        estimativa,
        referenciaUrl,
        rs.getBoolean("origem_ambigua"),
        rs.getBoolean("ambiguidade_resolvida"),
        rs.getBoolean("forcar_novo"),
        lerInstant(rs, "criado_em"),
        lerInstant(rs, "atualizado_em"));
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
