package dev.jnta.orbe.study.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ItemEstudoTest {

  private static final Instant T0 = Instant.parse("2026-12-29T12:00:00Z");
  private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID TAREFA = UUID.fromString("22222222-2222-2222-2222-222222222222");

  private static ItemEstudo novo() {
    return ItemEstudo.criar(
        ID, TAREFA, "  Estatística  ", 40, " https://exemplo.org/a ", null, 0, T0);
  }

  @Test
  void criarNormalizaCamposEAbreNaFila() {
    ItemEstudo item = novo();

    assertThat(item.titulo()).isEqualTo("Estatística");
    assertThat(item.estimativaMinutos()).isEqualTo(40);
    assertThat(item.referenciaUrl()).isEqualTo("https://exemplo.org/a");
    assertThat(item.posicao()).isZero();
    assertThat(item.status()).isEqualTo(StatusItemEstudo.NA_FILA);
    assertThat(item.proximaRevisao()).isNull();
    assertThat(item.criadoEm()).isEqualTo(T0);
    assertThat(item.atualizadoEm()).isEqualTo(T0);
    assertThat(item.versao()).isZero();
    assertThat(item.removido()).isFalse();
    assertThat(item.concluido()).isFalse();
  }

  @Test
  void camposOpcionaisAceitamAusenciaEUrlVazia() {
    ItemEstudo item = ItemEstudo.criar(ID, TAREFA, "Leitura", null, "   ", null, 3, T0);

    assertThat(item.estimativaMinutos()).isNull();
    assertThat(item.referenciaUrl()).isNull();
    assertThat(item.proximaRevisao()).isNull();
    assertThat(item.posicao()).isEqualTo(3);
  }

  @Test
  void rejeitaTituloVazioLongoEstimativaInvalidaUrlInvalidaEPosicaoNegativa() {
    assertThatThrownBy(() -> ItemEstudo.criar(ID, TAREFA, "   ", null, null, null, 0, T0))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() -> ItemEstudo.criar(ID, TAREFA, "a".repeat(201), null, null, null, 0, T0))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() -> ItemEstudo.criar(ID, TAREFA, "Estudo", 0, null, null, 0, T0))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() -> ItemEstudo.criar(ID, TAREFA, "Estudo", 1441, null, null, 0, T0))
        .isInstanceOf(ErroDeDominio.class);
    assertThatThrownBy(
            () -> ItemEstudo.criar(ID, TAREFA, "Estudo", null, "ftp://exemplo.org", null, 0, T0))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.VALIDACAO));
    assertThatThrownBy(() -> ItemEstudo.criar(ID, TAREFA, "Estudo", null, null, null, -1, T0))
        .isInstanceOf(ErroDeDominio.class);
  }

  @Test
  void urlHttpValidaAceitaHttpHttpsERejeitaOutrosEsquemasOuMalformada() {
    assertThat(ItemEstudo.urlHttpValida("http://exemplo.org")).isTrue();
    assertThat(ItemEstudo.urlHttpValida("https://exemplo.org/a?b=1")).isTrue();
    assertThat(ItemEstudo.urlHttpValida("https://user@exemplo.org")).isTrue();
    assertThat(ItemEstudo.urlHttpValida("ftp://exemplo.org")).isFalse();
    assertThat(ItemEstudo.urlHttpValida("exemplo.org")).isFalse();
    assertThat(ItemEstudo.urlHttpValida("https://")).isFalse();
    assertThat(ItemEstudo.urlHttpValida("https://exemplo.org/%zz")).isFalse();
  }

  @Test
  void marcarEmFocoEIdempotenteEConflitaComItemConcluido() {
    ItemEstudo naFila = novo();
    ItemEstudo emFoco = naFila.marcarEmFoco(T0.plusSeconds(5));
    ItemEstudo deNovo = emFoco.marcarEmFoco(T0.plusSeconds(10));

    assertThat(emFoco.status()).isEqualTo(StatusItemEstudo.EM_FOCO);
    assertThat(emFoco.versao()).isEqualTo(1);
    assertThat(emFoco.atualizadoEm()).isEqualTo(T0.plusSeconds(5));
    assertThat(deNovo).isSameAs(emFoco);

    ItemEstudo concluido = naFila.concluir(T0.plusSeconds(20));
    assertThatThrownBy(() -> concluido.marcarEmFoco(T0.plusSeconds(30)))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
  }

  @Test
  void registrarEncerramentoNaoConcluiPorPadraoEAtualizaRevisaoSomenteQuandoInformada() {
    ItemEstudo emFoco = novo().marcarEmFoco(T0.plusSeconds(1));
    LocalDate revisaoAntiga = LocalDate.parse("2027-01-05");
    ItemEstudo comRevisao =
        new ItemEstudo(
            emFoco.id(),
            emFoco.tarefaId(),
            emFoco.titulo(),
            emFoco.estimativaMinutos(),
            emFoco.referenciaUrl(),
            emFoco.posicao(),
            emFoco.status(),
            revisaoAntiga,
            emFoco.criadoEm(),
            emFoco.atualizadoEm(),
            emFoco.versao(),
            emFoco.removidoEm());

    ItemEstudo semInformar =
        comRevisao.registrarEncerramento(T0.plusSeconds(60), DecisaoConclusao.NAO_INFORMAR, null);
    ItemEstudo continua =
        semInformar.registrarEncerramento(T0.plusSeconds(120), DecisaoConclusao.CONTINUA, null);
    ItemEstudo concluido =
        continua.registrarEncerramento(
            T0.plusSeconds(180), DecisaoConclusao.CONCLUIR, LocalDate.parse("2027-01-12"));

    assertThat(semInformar.status()).isEqualTo(StatusItemEstudo.NA_FILA);
    assertThat(semInformar.proximaRevisao()).isEqualTo(revisaoAntiga);
    assertThat(semInformar.versao()).isEqualTo(comRevisao.versao() + 1);
    assertThat(continua.status()).isEqualTo(StatusItemEstudo.NA_FILA);
    assertThat(continua.proximaRevisao()).isEqualTo(revisaoAntiga);
    assertThat(concluido.status()).isEqualTo(StatusItemEstudo.CONCLUIDO);
    assertThat(concluido.proximaRevisao()).isEqualTo(LocalDate.parse("2027-01-12"));
    assertThat(concluido.concluido()).isTrue();
  }

  @Test
  void concluirEReabrirSaoIdempotentesEMantemVersao() {
    ItemEstudo concluido = novo().concluir(T0.plusSeconds(10));
    ItemEstudo deNovo = concluido.concluir(T0.plusSeconds(20));
    ItemEstudo reaberto = concluido.reabrir(T0.plusSeconds(30));
    ItemEstudo reabertoDeNovo = reaberto.reabrir(T0.plusSeconds(40));

    assertThat(deNovo).isSameAs(concluido);
    assertThat(reaberto.status()).isEqualTo(StatusItemEstudo.NA_FILA);
    assertThat(reaberto.versao()).isEqualTo(concluido.versao() + 1);
    assertThat(reabertoDeNovo).isSameAs(reaberto);
  }

  @Test
  void moverRemoverERestaurarAlteramVersaoEPreservamCampos() {
    ItemEstudo item = novo();
    ItemEstudo movido = item.moverPara(2, T0.plusSeconds(10));
    ItemEstudo movidoDeNovo = movido.moverPara(2, T0.plusSeconds(20));
    ItemEstudo removido = movido.remover(T0.plusSeconds(30));
    ItemEstudo removidoDeNovo = removido.remover(T0.plusSeconds(40));
    ItemEstudo restaurado = removido.restaurar(T0.plusSeconds(50));

    assertThat(movido.posicao()).isEqualTo(2);
    assertThat(movido.versao()).isEqualTo(1);
    assertThat(movidoDeNovo).isSameAs(movido);
    assertThat(removido.removido()).isTrue();
    assertThat(removido.versao()).isEqualTo(2);
    assertThat(removidoDeNovo).isSameAs(removido);
    assertThat(restaurado.removido()).isFalse();
    assertThat(restaurado.versao()).isEqualTo(3);
    assertThat(restaurado.titulo()).isEqualTo("Estatística");
    assertThat(restaurado.estimativaMinutos()).isEqualTo(40);
    assertThatThrownBy(() -> removido.concluir(T0.plusSeconds(60)))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
  }

  @Test
  void enumsConvertemValoresEConstantes() {
    assertThat(StatusItemEstudo.deValor("na_fila")).isEqualTo(StatusItemEstudo.NA_FILA);
    assertThat(StatusItemEstudo.deValor("em_foco")).isEqualTo(StatusItemEstudo.EM_FOCO);
    assertThat(StatusItemEstudo.deValor("concluido")).isEqualTo(StatusItemEstudo.CONCLUIDO);
    assertThat(DecisaoConclusao.deValor(null)).isEqualTo(DecisaoConclusao.NAO_INFORMAR);
    assertThat(DecisaoConclusao.deValor(" ")).isEqualTo(DecisaoConclusao.NAO_INFORMAR);
    assertThat(DecisaoConclusao.deValor("concluir")).isEqualTo(DecisaoConclusao.CONCLUIR);
    assertThat(DecisaoConclusao.deValor("continua")).isEqualTo(DecisaoConclusao.CONTINUA);
    assertThat(Dificuldade.deValor(null)).isNull();
    assertThat(Dificuldade.deValor("tranquila")).isEqualTo(Dificuldade.TRANQUILA);
    assertThat(Dificuldade.deValor("alguma_dificuldade")).isEqualTo(Dificuldade.ALGUMA_DIFICULDADE);
    assertThat(Dificuldade.deValor("dificil")).isEqualTo(Dificuldade.DIFICIL);
    assertThat(DirecaoMovimento.deValor("cima")).isEqualTo(DirecaoMovimento.CIMA);
    assertThat(DirecaoMovimento.deValor("baixo")).isEqualTo(DirecaoMovimento.BAIXO);
    assertThat(DirecaoMovimento.CIMA.valor()).isEqualTo("cima");
    assertThat(DirecaoMovimento.BAIXO.valor()).isEqualTo("baixo");
    assertThat(StatusItemEstudo.EM_FOCO.valor()).isEqualTo("em_foco");
    assertThat(DecisaoConclusao.CONCLUIR.valor()).isEqualTo("concluir");
    assertThat(Dificuldade.DIFICIL.valor()).isEqualTo("dificil");
    assertThatThrownBy(() -> StatusItemEstudo.deValor("x"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> DecisaoConclusao.deValor("x")).isInstanceOf(ErroDeDominio.class);
    assertThatThrownBy(() -> Dificuldade.deValor("x")).isInstanceOf(ErroDeDominio.class);
    assertThatThrownBy(() -> DirecaoMovimento.deValor(null)).isInstanceOf(ErroDeDominio.class);
  }
}
