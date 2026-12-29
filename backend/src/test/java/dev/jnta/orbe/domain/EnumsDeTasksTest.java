package dev.jnta.orbe.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jnta.orbe.tasks.domain.StatusSessao;
import dev.jnta.orbe.tasks.domain.StatusTarefa;
import dev.jnta.orbe.tasks.domain.TipoIntervalo;
import org.junit.jupiter.api.Test;

class EnumsDeTasksTest {

  @Test
  void statusDeTarefaFazIdaEVoltaDoValorPersistido() {
    for (StatusTarefa status : StatusTarefa.values()) {
      assertThat(StatusTarefa.deValor(status.valor())).isEqualTo(status);
    }
    assertThat(StatusTarefa.ABERTA.valor()).isEqualTo("aberta");
    assertThat(StatusTarefa.CONCLUIDA.valor()).isEqualTo("concluida");
    assertThatThrownBy(() -> StatusTarefa.deValor("desconhecido"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void statusDeSessaoFazIdaEVoltaDoValorPersistido() {
    for (StatusSessao status : StatusSessao.values()) {
      assertThat(StatusSessao.deValor(status.valor())).isEqualTo(status);
    }
    assertThat(StatusSessao.ATIVA.valor()).isEqualTo("ativa");
    assertThat(StatusSessao.PAUSADA.valor()).isEqualTo("pausada");
    assertThat(StatusSessao.ENCERRADA.valor()).isEqualTo("encerrada");
    assertThatThrownBy(() -> StatusSessao.deValor("desconhecido"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void tipoDeIntervaloFazIdaEVoltaDoValorPersistido() {
    for (TipoIntervalo tipo : TipoIntervalo.values()) {
      assertThat(TipoIntervalo.deValor(tipo.valor())).isEqualTo(tipo);
    }
    assertThat(TipoIntervalo.TRABALHO.valor()).isEqualTo("trabalho");
    assertThat(TipoIntervalo.PAUSA.valor()).isEqualTo("pausa");
    assertThatThrownBy(() -> TipoIntervalo.deValor("desconhecido"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
