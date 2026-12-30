package dev.jnta.orbe.capture.domain;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Regras puras de validação, duplicata, ambiguidade e pendência de estudo de um item. */
public final class AvaliadorDeItens {

  public static final int TITULO_MAXIMO = 200;
  public static final int ESTIMATIVA_MINIMA = 1;
  public static final int ESTIMATIVA_MAXIMA = 1440;
  public static final int TITULO_MINIMO_LETRAS = 3;

  public static final String MOTIVO_INVALIDO =
      "Corrija os campos marcados para confirmar este item.";
  public static final String MOTIVO_REVISAO =
      "A frase tem mais de uma leitura possível. Confirme o tipo e o título antes de criar.";

  private AvaliadorDeItens() {}

  public static Map<String, String> validarCampos(ItemDeCaptura item) {
    Objects.requireNonNull(item, "item");
    Map<String, String> erros = new LinkedHashMap<>();
    String titulo = item.tituloLimpo();
    if (titulo.isEmpty()) {
      erros.put(AvaliacaoDeItem.CAMPO_TITULO, "Informe um título para o item.");
    } else if (titulo.length() > TITULO_MAXIMO) {
      erros.put(
          AvaliacaoDeItem.CAMPO_TITULO,
          "O título deve ter no máximo " + TITULO_MAXIMO + " caracteres.");
    } else if (titulo.replaceAll("[^\\p{L}\\p{N}]", "").length() < TITULO_MINIMO_LETRAS) {
      erros.put(
          AvaliacaoDeItem.CAMPO_TITULO,
          "Informe um título com pelo menos " + TITULO_MINIMO_LETRAS + " letras ou números.");
    }
    if (item.tipo() == TipoItemCaptura.ESTUDO) {
      Integer estimativa = item.estimativaMinutos();
      if (estimativa != null
          && (estimativa < ESTIMATIVA_MINIMA || estimativa > ESTIMATIVA_MAXIMA)) {
        erros.put(
            AvaliacaoDeItem.CAMPO_ESTIMATIVA,
            "Informe um número inteiro de minutos entre "
                + ESTIMATIVA_MINIMA
                + " e "
                + ESTIMATIVA_MAXIMA
                + ".");
      }
      String url = item.referenciaUrl() == null ? "" : item.referenciaUrl().trim();
      if (!url.isEmpty() && !urlHttpValida(url)) {
        erros.put(
            AvaliacaoDeItem.CAMPO_REFERENCIA, "Informe uma URL http(s) válida ou deixe em branco.");
      }
    }
    return erros;
  }

  /**
   * Avalia um item contra os demais itens da captura e os títulos de tarefas e estudos existentes.
   *
   * <p>Precedência: inválido &gt; pendente por duplicata &gt; pendente por revisão de interpretação
   * &gt; pronto (tarefa e estudo, com {@code study} disponível).
   */
  public static AvaliacaoDeItem avaliar(
      ItemDeCaptura item,
      List<ItemDeCaptura> itensDaCaptura,
      List<String> titulosTarefasExistentes,
      List<String> titulosEstudosExistentes) {
    Objects.requireNonNull(item, "item");
    Objects.requireNonNull(itensDaCaptura, "itensDaCaptura");
    Objects.requireNonNull(titulosTarefasExistentes, "titulosTarefasExistentes");
    Objects.requireNonNull(titulosEstudosExistentes, "titulosEstudosExistentes");
    Map<String, String> erros = validarCampos(item);
    if (!erros.isEmpty()) {
      return new AvaliacaoDeItem(StatusItemCaptura.INVALIDO, MOTIVO_INVALIDO, erros);
    }
    String normalizado = item.tituloNormalizado();
    if (!item.forcarNovo()) {
      for (String existente : titulosEstudosExistentes) {
        if (normalizar(existente).equals(normalizado)) {
          return new AvaliacaoDeItem(
              StatusItemCaptura.PENDENTE_DUPLICATA,
              "Já existe um estudo com este título: “"
                  + existente.trim()
                  + "”. Confira antes de criar outro registro.",
              Map.of());
        }
      }
      for (String existente : titulosTarefasExistentes) {
        if (normalizar(existente).equals(normalizado)) {
          return new AvaliacaoDeItem(
              StatusItemCaptura.PENDENTE_DUPLICATA,
              "Já existe uma tarefa com este título: “"
                  + existente.trim()
                  + "”. Confira antes de criar outro registro.",
              Map.of());
        }
      }
      for (ItemDeCaptura outro : itensDaCaptura) {
        if (!outro.id().equals(item.id()) && outro.tituloNormalizado().equals(normalizado)) {
          return new AvaliacaoDeItem(
              StatusItemCaptura.PENDENTE_DUPLICATA,
              "Já existe outro item nesta captura com este título: “"
                  + outro.tituloLimpo()
                  + "”. Confira ou descarte um deles antes de confirmar.",
              Map.of());
        }
      }
    }
    if (item.origemAmbigua() && !item.ambiguidadeResolvida()) {
      return new AvaliacaoDeItem(StatusItemCaptura.PENDENTE_REVISAO, MOTIVO_REVISAO, Map.of());
    }
    return new AvaliacaoDeItem(StatusItemCaptura.PRONTO, "", Map.of());
  }

  public static String normalizar(String titulo) {
    return titulo.trim().toLowerCase(Locale.ROOT);
  }

  private static boolean urlHttpValida(String url) {
    try {
      URI uri = new URI(url);
      String esquema = uri.getScheme();
      if (esquema == null
          || !(esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https"))) {
        return false;
      }
      @Nullable String host = uri.getHost();
      if (host != null && !host.isBlank()) {
        return true;
      }
      @Nullable String autoridade = uri.getRawAuthority();
      return autoridade != null && !autoridade.isBlank();
    } catch (java.net.URISyntaxException erro) {
      return false;
    }
  }
}
