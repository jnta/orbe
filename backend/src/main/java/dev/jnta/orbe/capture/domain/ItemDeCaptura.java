package dev.jnta.orbe.capture.domain;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Item editável de uma captura. Campos podem estar inválidos no rascunho: a validação é calculada
 * em {@link AvaliadorDeItens} para sinalizar o item sem impedir a persistência do rascunho.
 */
public record ItemDeCaptura(
    UUID id,
    UUID capturaId,
    int ordem,
    String trecho,
    TipoItemCaptura tipo,
    String titulo,
    @Nullable Integer estimativaMinutos,
    @Nullable String referenciaUrl,
    boolean origemAmbigua,
    boolean ambiguidadeResolvida,
    boolean forcarNovo,
    Instant criadoEm,
    Instant atualizadoEm) {

  public ItemDeCaptura {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(capturaId, "capturaId");
    if (ordem < 0) {
      throw new IllegalArgumentException("A ordem do item não pode ser negativa.");
    }
    Objects.requireNonNull(trecho, "trecho");
    Objects.requireNonNull(tipo, "tipo");
    Objects.requireNonNull(titulo, "titulo");
    Objects.requireNonNull(criadoEm, "criadoEm");
    Objects.requireNonNull(atualizadoEm, "atualizadoEm");
  }

  public static ItemDeCaptura criar(
      UUID id, UUID capturaId, int ordem, ItemInterpretado interpretado, Instant agora) {
    Objects.requireNonNull(interpretado, "interpretado");
    Objects.requireNonNull(agora, "agora");
    return new ItemDeCaptura(
        id,
        capturaId,
        ordem,
        interpretado.trecho(),
        interpretado.tipo(),
        interpretado.titulo(),
        interpretado.estimativaMinutos(),
        null,
        interpretado.origemAmbigua(),
        false,
        false,
        agora,
        agora);
  }

  public ItemDeCaptura editar(
      String novoTitulo,
      TipoItemCaptura novoTipo,
      @Nullable Integer novaEstimativaMinutos,
      @Nullable String novaReferenciaUrl,
      Instant agora) {
    Objects.requireNonNull(novoTitulo, "titulo");
    Objects.requireNonNull(novoTipo, "tipo");
    Objects.requireNonNull(agora, "agora");
    return new ItemDeCaptura(
        id,
        capturaId,
        ordem,
        trecho,
        novoTipo,
        novoTitulo,
        novaEstimativaMinutos,
        novaReferenciaUrl,
        origemAmbigua,
        ambiguidadeResolvida,
        forcarNovo,
        criadoEm,
        agora);
  }

  public ItemDeCaptura manterComoNovo(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new ItemDeCaptura(
        id,
        capturaId,
        ordem,
        trecho,
        tipo,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        origemAmbigua,
        ambiguidadeResolvida,
        true,
        criadoEm,
        agora);
  }

  public ItemDeCaptura confirmarInterpretacao(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    return new ItemDeCaptura(
        id,
        capturaId,
        ordem,
        trecho,
        tipo,
        titulo,
        estimativaMinutos,
        referenciaUrl,
        origemAmbigua,
        true,
        forcarNovo,
        criadoEm,
        agora);
  }

  public String tituloLimpo() {
    return titulo.trim();
  }

  public String tituloNormalizado() {
    return tituloLimpo().toLowerCase(Locale.ROOT);
  }
}
