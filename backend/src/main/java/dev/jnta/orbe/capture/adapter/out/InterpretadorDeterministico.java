package dev.jnta.orbe.capture.adapter.out;

import dev.jnta.orbe.capture.application.port.out.InterpretadorDeCaptura;
import dev.jnta.orbe.capture.domain.ItemInterpretado;
import dev.jnta.orbe.capture.domain.TipoItemCaptura;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Adapter padrão determinístico e sem rede para {@link InterpretadorDeCaptura}.
 *
 * <p>Regras (espelham o protótipo aprovado):
 *
 * <ul>
 *   <li>divide o texto por quebras de linha e ponto e vírgula; ignora trechos sem letras;
 *   <li>extrai a primeira duração no formato {@code <n> min|minutos|h|horas} (horas × 60) e remove
 *       a duração do título;
 *   <li>marca como estudo trechos com palavras-chave de estudo/leitura (estudar, estudo, ler,
 *       leitura, revisar, assistir, capítulo, matéria, estatística, arquitetura, química);
 *   <li>marca como ambíguo trechos com “talvez”, “acho que”, “não sei” ou terminados em “?”;
 *   <li>colapsa espaços e capitaliza a primeira letra do título. Não extrai URL automaticamente.
 * </ul>
 */
@Component
public class InterpretadorDeterministico implements InterpretadorDeCaptura {

  private static final int CASAMENTO_UNICODE = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
  private static final Pattern DURACAO =
      Pattern.compile("(?i)\\b(\\d+)\\s*(min|minutos?|h|horas?)\\b");
  private static final Pattern ESTUDO =
      Pattern.compile(
          "\\b(estudar|estudo|ler|leitura|revisar|assistir|cap[ií]tulo|mat[eé]ria|"
              + "estat[ií]stica|arquitetura|qu[ií]mica)\\b",
          CASAMENTO_UNICODE);
  private static final Pattern AMBIGUO =
      Pattern.compile("\\b(talvez|acho que|n[aã]o sei)\\b", CASAMENTO_UNICODE);
  private static final Pattern LETRA = Pattern.compile("\\p{L}");
  private static final Pattern ESPACOS = Pattern.compile("\\s+");
  private static final Pattern SEPARADORES = Pattern.compile("[\\n;]+");

  @Override
  public List<ItemInterpretado> interpretar(String texto) {
    Objects.requireNonNull(texto, "texto");
    List<ItemInterpretado> itens = new ArrayList<>();
    for (String parteCrua : separar(texto)) {
      String parte = parteCrua.trim();
      if (parte.isEmpty() || !LETRA.matcher(parte).find()) {
        continue;
      }
      String titulo = parte;
      Integer estimativa = null;
      Matcher duracao = DURACAO.matcher(parte);
      if (duracao.find()) {
        String quantidade = Objects.requireNonNull(duracao.group(1));
        String unidade = Objects.requireNonNull(duracao.group(2));
        estimativa = extrairMinutos(quantidade, unidade);
        Pattern alvo =
            Pattern.compile(
                "\\b"
                    + Pattern.quote(quantidade)
                    + "\\s*"
                    + Pattern.quote(unidade)
                    + "(?:\\s+de)?\\b",
                CASAMENTO_UNICODE);
        titulo = alvo.matcher(titulo).replaceFirst(" ");
      }
      titulo = ESPACOS.matcher(titulo).replaceAll(" ").trim();
      if (!titulo.isEmpty()) {
        titulo = Character.toUpperCase(titulo.charAt(0)) + titulo.substring(1);
      }
      boolean estudo = ESTUDO.matcher(parte).find();
      boolean ambiguo = AMBIGUO.matcher(parte).find() || parte.endsWith("?");
      itens.add(
          new ItemInterpretado(
              parte,
              estudo ? TipoItemCaptura.ESTUDO : TipoItemCaptura.TAREFA,
              titulo,
              estimativa,
              ambiguo));
    }
    return List.copyOf(itens);
  }

  private static List<String> separar(String texto) {
    List<String> partes = new ArrayList<>();
    Matcher separador = SEPARADORES.matcher(texto);
    int inicio = 0;
    while (separador.find()) {
      partes.add(texto.substring(inicio, separador.start()));
      inicio = separador.end();
    }
    partes.add(texto.substring(inicio));
    return partes;
  }

  private static @Nullable Integer extrairMinutos(String quantidade, String unidade) {
    long valor;
    try {
      valor = Long.parseLong(quantidade);
    } catch (NumberFormatException erro) {
      return null;
    }
    boolean horas = unidade.toLowerCase(Locale.ROOT).startsWith("h");
    if (horas) {
      valor = valor > Long.MAX_VALUE / 60 ? Long.MAX_VALUE : valor * 60;
    }
    return valor > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) valor;
  }
}
