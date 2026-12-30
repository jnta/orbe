package dev.jnta.orbe.capture.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jnta.orbe.capture.domain.ItemInterpretado;
import dev.jnta.orbe.capture.domain.TipoItemCaptura;
import java.util.List;
import org.junit.jupiter.api.Test;

class InterpretadorDeterministicoTest {

  private final InterpretadorDeterministico interpretador = new InterpretadorDeterministico();

  @Test
  void separaPorPontoEVirgulaEQuebraDeLinhaEIgnoraTrechosSemLetras() {
    List<ItemInterpretado> itens =
        interpretador.interpretar("Ligar para o dentista; 123 456\n\nEnviar proposta");

    assertThat(itens).hasSize(2);
    assertThat(itens.get(0).trecho()).isEqualTo("Ligar para o dentista");
    assertThat(itens.get(0).tipo()).isEqualTo(TipoItemCaptura.TAREFA);
    assertThat(itens.get(0).titulo()).isEqualTo("Ligar para o dentista");
    assertThat(itens.get(0).origemAmbigua()).isFalse();
    assertThat(itens.get(1).titulo()).isEqualTo("Enviar proposta");
  }

  @Test
  void extraiDuracaoEmMinutosEHorasERemoveDoTitulo() {
    ItemInterpretado minutos =
        interpretador.interpretar("Estudar 40 min de estatística").getFirst();
    ItemInterpretado horas = interpretador.interpretar("Revisar 2 horas de arquitetura").getFirst();
    ItemInterpretado umaHora = interpretador.interpretar("Ler 1 h de capítulo").getFirst();

    assertThat(minutos.tipo()).isEqualTo(TipoItemCaptura.ESTUDO);
    assertThat(minutos.titulo()).isEqualTo("Estudar estatística");
    assertThat(minutos.estimativaMinutos()).isEqualTo(40);
    assertThat(horas.tipo()).isEqualTo(TipoItemCaptura.ESTUDO);
    assertThat(horas.titulo()).isEqualTo("Revisar arquitetura");
    assertThat(horas.estimativaMinutos()).isEqualTo(120);
    assertThat(umaHora.estimativaMinutos()).isEqualTo(60);
    assertThat(umaHora.titulo()).isEqualTo("Ler capítulo");
  }

  @Test
  void reconhecePalavrasChaveDeEstudoSemDiferenciarCaixaOuAcento() {
    assertThat(interpretador.interpretar("ESTUDO de química").getFirst().tipo())
        .isEqualTo(TipoItemCaptura.ESTUDO);
    assertThat(interpretador.interpretar("assistir aula").getFirst().tipo())
        .isEqualTo(TipoItemCaptura.ESTUDO);
    assertThat(interpretador.interpretar("estatística básica").getFirst().tipo())
        .isEqualTo(TipoItemCaptura.ESTUDO);
    assertThat(interpretador.interpretar("comprar pão").getFirst().tipo())
        .isEqualTo(TipoItemCaptura.TAREFA);
  }

  @Test
  void reconhecePalavrasChaveEAcentuadasEmMaiuscula() {
    for (String trecho : List.of("QUÍMICA", "ESTATÍSTICA", "MATÉRIA", "CAPÍTULO")) {
      assertThat(interpretador.interpretar(trecho).getFirst().tipo())
          .as(trecho)
          .isEqualTo(TipoItemCaptura.ESTUDO);
    }
    assertThat(
            interpretador.interpretar("NÃO SEI se ligar para o banco").getFirst().origemAmbigua())
        .isTrue();
    assertThat(interpretador.interpretar("ACHO QUE enviar proposta").getFirst().origemAmbigua())
        .isTrue();
    assertThat(interpretador.interpretar("TALVEZ ligar para o banco").getFirst().origemAmbigua())
        .isTrue();
  }

  @Test
  void marcaAmbiguidadePorPalavraChaveOuInterrogacaoNoFim() {
    assertThat(interpretador.interpretar("talvez ligar para o banco").getFirst().origemAmbigua())
        .isTrue();
    assertThat(interpretador.interpretar("Acho que enviar proposta").getFirst().origemAmbigua())
        .isTrue();
    assertThat(interpretador.interpretar("Não sei se revisar contrato").getFirst().origemAmbigua())
        .isTrue();
    assertThat(interpretador.interpretar("Enviar proposta?").getFirst().origemAmbigua()).isTrue();
    assertThat(interpretador.interpretar("Enviar proposta").getFirst().origemAmbigua()).isFalse();
  }

  @Test
  void normalizaEspacosECapitalizaPrimeiraLetra() {
    ItemInterpretado item = interpretador.interpretar("     enviar    proposta   ").getFirst();

    assertThat(item.titulo()).isEqualTo("Enviar proposta");
    assertThat(item.trecho()).isEqualTo("enviar    proposta");
    assertThat(item.estimativaMinutos()).isNull();
  }

  @Test
  void naoReconheceItensQuandoTextoSoTemNumerosOuPontuacao() {
    assertThat(interpretador.interpretar("123 456; ---; \n")).isEmpty();
  }

  @Test
  void duracaoAcimaDoLimiteFicaParaValidacaoSinalizar() {
    ItemInterpretado item = interpretador.interpretar("Estudar 50 horas de matemática").getFirst();

    assertThat(item.estimativaMinutos()).isEqualTo(3000);
  }
}
