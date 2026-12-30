package dev.jnta.orbe.capture.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class AvaliadorDeItensTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");
  private static final UUID CAPTURA = UUID.randomUUID();

  private static ItemDeCaptura item(
      TipoItemCaptura tipo,
      String titulo,
      @Nullable Integer estimativa,
      @Nullable String url,
      boolean ambigua,
      boolean resolvida,
      boolean forcarNovo) {
    return new ItemDeCaptura(
        UUID.randomUUID(),
        CAPTURA,
        0,
        titulo,
        tipo,
        titulo,
        estimativa,
        url,
        ambigua,
        resolvida,
        forcarNovo,
        T0,
        T0);
  }

  private static ItemDeCaptura tarefa(String titulo) {
    return item(TipoItemCaptura.TAREFA, titulo, null, null, false, false, false);
  }

  private static AvaliacaoDeItem avaliar(
      ItemDeCaptura item, List<ItemDeCaptura> irmaos, List<String> tarefas) {
    return AvaliadorDeItens.avaliar(item, irmaos, tarefas, List.of());
  }

  @Test
  void validaTituloVazioLongoEPoucasLetras() {
    assertThat(AvaliadorDeItens.validarCampos(tarefa("   ")))
        .containsEntry("titulo", "Informe um título para o item.");
    assertThat(AvaliadorDeItens.validarCampos(tarefa("a".repeat(201))))
        .containsEntry("titulo", "O título deve ter no máximo 200 caracteres.");
    assertThat(AvaliadorDeItens.validarCampos(tarefa("a b")))
        .containsEntry("titulo", "Informe um título com pelo menos 3 letras ou números.");
    assertThat(AvaliadorDeItens.validarCampos(tarefa("  abc  "))).isEmpty();
    assertThat(AvaliadorDeItens.validarCampos(tarefa("a".repeat(200)))).isEmpty();
  }

  @Test
  void validaEstimativaEUrlApenasParaEstudo() {
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(TipoItemCaptura.ESTUDO, "Estudar química", null, "", false, false, false)))
        .isEmpty();
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(
                    TipoItemCaptura.ESTUDO,
                    "Estudar química",
                    1,
                    "http://exemplo.org",
                    false,
                    false,
                    false)))
        .isEmpty();
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(
                    TipoItemCaptura.ESTUDO,
                    "Estudar química",
                    1440,
                    "https://exemplo.org/a",
                    false,
                    false,
                    false)))
        .isEmpty();
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(TipoItemCaptura.ESTUDO, "Estudar química", 0, null, false, false, false)))
        .containsEntry("estimativaMinutos", "Informe um número inteiro de minutos entre 1 e 1440.");
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(TipoItemCaptura.ESTUDO, "Estudar química", 1441, null, false, false, false)))
        .containsKey("estimativaMinutos");
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(
                    TipoItemCaptura.ESTUDO,
                    "Estudar química",
                    40,
                    "ftp://exemplo.org",
                    false,
                    false,
                    false)))
        .containsEntry("referenciaUrl", "Informe uma URL http(s) válida ou deixe em branco.");
    assertThat(
            AvaliadorDeItens.validarCampos(
                item(
                    TipoItemCaptura.TAREFA,
                    "Ligar para o banco",
                    0,
                    "ftp://x",
                    false,
                    false,
                    false)))
        .isEmpty();
  }

  @Test
  void precedenciaInvalidoMaiorQueDuplicataMaiorQueRevisaoMaiorQuePronto() {
    ItemDeCaptura invalido = item(TipoItemCaptura.ESTUDO, "x", 0, null, true, false, false);
    assertThat(avaliar(invalido, List.of(invalido), List.of("x")).status())
        .isEqualTo(StatusItemCaptura.INVALIDO);

    ItemDeCaptura duplicado =
        item(TipoItemCaptura.TAREFA, "Enviar proposta", null, null, true, false, false);
    assertThat(avaliar(duplicado, List.of(duplicado), List.of("  enviar PROPOSTA  ")).status())
        .isEqualTo(StatusItemCaptura.PENDENTE_DUPLICATA);

    ItemDeCaptura ambiguo =
        item(TipoItemCaptura.TAREFA, "Enviar proposta", null, null, true, false, false);
    assertThat(avaliar(ambiguo, List.of(ambiguo), List.of()).status())
        .isEqualTo(StatusItemCaptura.PENDENTE_REVISAO);

    ItemDeCaptura estudo =
        item(TipoItemCaptura.ESTUDO, "Estudar química", 40, null, false, false, false);
    AvaliacaoDeItem avaliacaoEstudo = avaliar(estudo, List.of(estudo), List.of());
    assertThat(avaliacaoEstudo.status()).isEqualTo(StatusItemCaptura.PRONTO);
    assertThat(avaliacaoEstudo.motivo()).isEmpty();
  }

  @Test
  void duplicataComparaComEstudoTarefaExistenteEComItemIrmao() {
    ItemDeCaptura item = tarefa("Enviar proposta");
    ItemDeCaptura irmao = tarefa("  enviar PROPOSTA ");
    ItemDeCaptura outro = tarefa("Ligar para o banco");

    AvaliacaoDeItem porTarefa = avaliar(item, List.of(item), List.of("Enviar Proposta"));
    AvaliacaoDeItem porEstudo =
        AvaliadorDeItens.avaliar(item, List.of(item), List.of(), List.of("Enviar Proposta"));
    AvaliacaoDeItem porIrmao = avaliar(item, List.of(item, irmao), List.of());
    AvaliacaoDeItem semDuplicata = avaliar(item, List.of(item, outro), List.of("Outra tarefa"));

    assertThat(porTarefa.status()).isEqualTo(StatusItemCaptura.PENDENTE_DUPLICATA);
    assertThat(porTarefa.motivo()).contains("Já existe uma tarefa").contains("Enviar Proposta");
    assertThat(porEstudo.status()).isEqualTo(StatusItemCaptura.PENDENTE_DUPLICATA);
    assertThat(porEstudo.motivo()).contains("Já existe um estudo").contains("Enviar Proposta");
    assertThat(porIrmao.status()).isEqualTo(StatusItemCaptura.PENDENTE_DUPLICATA);
    assertThat(porIrmao.motivo()).contains("outro item nesta captura");
    assertThat(semDuplicata.status()).isEqualTo(StatusItemCaptura.PRONTO);
    assertThat(semDuplicata.motivo()).isEmpty();
  }

  @Test
  void estudoDuplicadoContraEstudoExistenteEContraIrmao() {
    ItemDeCaptura estudo =
        item(TipoItemCaptura.ESTUDO, "Estudar química", 40, null, false, false, false);
    ItemDeCaptura irmao =
        item(TipoItemCaptura.ESTUDO, "estudar QUÍMICA", 40, null, false, false, false);

    AvaliacaoDeItem porExistente =
        AvaliadorDeItens.avaliar(estudo, List.of(estudo), List.of(), List.of("  Estudar Química "));
    AvaliacaoDeItem porIrmao =
        AvaliadorDeItens.avaliar(estudo, List.of(estudo, irmao), List.of(), List.of());

    assertThat(porExistente.status()).isEqualTo(StatusItemCaptura.PENDENTE_DUPLICATA);
    assertThat(porExistente.motivo()).contains("Já existe um estudo").contains("Estudar Química");
    assertThat(porIrmao.status()).isEqualTo(StatusItemCaptura.PENDENTE_DUPLICATA);
    assertThat(porIrmao.motivo()).contains("outro item nesta captura");
  }

  @Test
  void forcarNovoEResolverInterpretacaoLiberamStatus() {
    ItemDeCaptura forcado =
        item(TipoItemCaptura.TAREFA, "Enviar proposta", null, null, false, false, true);
    ItemDeCaptura resolvido =
        item(TipoItemCaptura.TAREFA, "Enviar proposta", null, null, true, true, false);
    ItemDeCaptura estudoForcado =
        item(TipoItemCaptura.ESTUDO, "Estudar química", 40, null, true, true, true);

    assertThat(avaliar(forcado, List.of(forcado), List.of("Enviar proposta")).status())
        .isEqualTo(StatusItemCaptura.PRONTO);
    assertThat(avaliar(resolvido, List.of(resolvido), List.of()).status())
        .isEqualTo(StatusItemCaptura.PRONTO);
    assertThat(
            AvaliadorDeItens.avaliar(
                    estudoForcado, List.of(estudoForcado), List.of(), List.of("Estudar química"))
                .status())
        .isEqualTo(StatusItemCaptura.PRONTO);
  }

  @Test
  void estudoValidoResolvidoEPronto() {
    ItemDeCaptura estudo =
        item(
            TipoItemCaptura.ESTUDO, "Estudar química", 40, "https://exemplo.org", true, true, true);

    assertThat(avaliar(estudo, List.of(estudo), List.of()).status())
        .isEqualTo(StatusItemCaptura.PRONTO);
  }

  @Provide
  Arbitrary<String> titulosValidos() {
    return Arbitraries.strings().withCharRange('a', 'z').ofMinLength(3).ofMaxLength(200);
  }

  @Provide
  Arbitrary<String> titulosInvalidos() {
    return Arbitraries.of("", "   ", "!!", "ab", "12");
  }

  @Provide
  Arbitrary<Integer> estimativasInvalidas() {
    return Arbitraries.integers()
        .between(-1000, 100_000)
        .filter(valor -> valor <= 0 || valor >= 1441);
  }

  @Property
  void tarefaValidaSemDuplicataNaoAmbiguaSemprePronta(@ForAll("titulosValidos") String titulo) {
    ItemDeCaptura item = tarefa(titulo);

    AvaliacaoDeItem avaliacao = avaliar(item, List.of(item), List.of());

    assertThat(avaliacao.status()).isEqualTo(StatusItemCaptura.PRONTO);
  }

  @Property
  void tituloComPoucosCaracteresAlfanumericosSempreInvalido(
      @ForAll("titulosInvalidos") String titulo) {
    ItemDeCaptura item = tarefa(titulo);

    AvaliacaoDeItem avaliacao = avaliar(item, List.of(item), List.of());

    assertThat(avaliacao.status()).isEqualTo(StatusItemCaptura.INVALIDO);
    assertThat(avaliacao.erros()).containsKey("titulo");
  }

  @Property
  void estudoValidoSemDuplicataNaoAmbiguaSemprePronto(@ForAll("titulosValidos") String titulo) {
    ItemDeCaptura estudo =
        item(TipoItemCaptura.ESTUDO, titulo, 40, "https://exemplo.org", false, false, false);

    AvaliacaoDeItem avaliacao = avaliar(estudo, List.of(estudo), List.of());

    assertThat(avaliacao.status()).isEqualTo(StatusItemCaptura.PRONTO);
  }

  @Property
  void estimativaForaDoIntervaloDeixaEstudoInvalido(
      @ForAll("estimativasInvalidas") int estimativa) {
    ItemDeCaptura estudo =
        item(TipoItemCaptura.ESTUDO, "Estudar química", estimativa, null, false, false, false);

    AvaliacaoDeItem avaliacao = avaliar(estudo, List.of(estudo), List.of());

    assertThat(avaliacao.status()).isEqualTo(StatusItemCaptura.INVALIDO);
    assertThat(avaliacao.erros()).containsKey("estimativaMinutos");
  }
}
