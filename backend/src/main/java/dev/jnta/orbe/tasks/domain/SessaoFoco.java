package dev.jnta.orbe.tasks.domain;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Sessão de foco de uma tarefa. O tempo trabalhado é sempre calculado a partir dos intervalos
 * persistidos (trabalho fecha ao pausar/encerrar; pausa fecha ao retomar/encerrar), nunca por um
 * contador em memória. Há no máximo uma sessão aberta (ativa ou pausada) por vez.
 */
public record SessaoFoco(
    UUID id,
    UUID tarefaId,
    StatusSessao status,
    Instant iniciadaEm,
    @Nullable Instant encerradaEm,
    List<IntervaloSessao> intervalos,
    long versao) {

  public SessaoFoco {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(tarefaId, "tarefaId");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(iniciadaEm, "iniciadaEm");
    intervalos = List.copyOf(Objects.requireNonNull(intervalos, "intervalos"));
    if (versao < 0) {
      throw ErroDeDominio.validacao("A versão da sessão não pode ser negativa.");
    }
    if (status == StatusSessao.ENCERRADA && encerradaEm == null) {
      throw ErroDeDominio.validacao("Uma sessão encerrada precisa de encerradaEm.");
    }
    if (status != StatusSessao.ENCERRADA && encerradaEm != null) {
      throw ErroDeDominio.validacao("Uma sessão em andamento não pode ter encerradaEm.");
    }
    validarIntervalos(intervalos, status, iniciadaEm);
  }

  private static void validarIntervalos(
      List<IntervaloSessao> intervalos, StatusSessao status, Instant iniciadaEm) {
    if (intervalos.isEmpty()) {
      throw ErroDeDominio.validacao("Uma sessão precisa ter ao menos um intervalo.");
    }
    for (int i = 0; i < intervalos.size(); i++) {
      IntervaloSessao atual = intervalos.get(i);
      boolean ultimo = i == intervalos.size() - 1;
      if (!ultimo && atual.aberto()) {
        throw ErroDeDominio.validacao("Somente o último intervalo pode estar aberto.");
      }
      if (i == 0) {
        if (!atual.inicioEm().equals(iniciadaEm)) {
          throw ErroDeDominio.validacao("O primeiro intervalo deve começar junto com a sessão.");
        }
        if (atual.tipo() != TipoIntervalo.TRABALHO) {
          throw ErroDeDominio.validacao("A sessão deve começar com trabalho.");
        }
      } else {
        IntervaloSessao anterior = intervalos.get(i - 1);
        if (anterior.tipo() == atual.tipo()) {
          throw ErroDeDominio.validacao("Intervalos devem alternar entre trabalho e pausa.");
        }
        if (anterior.fimEm() == null || atual.inicioEm().isBefore(anterior.fimEm())) {
          throw ErroDeDominio.validacao("Intervalos não podem se sobrepor.");
        }
      }
    }
    IntervaloSessao ultimo = intervalos.getLast();
    if (status == StatusSessao.ATIVA) {
      if (ultimo.tipo() != TipoIntervalo.TRABALHO || !ultimo.aberto()) {
        throw ErroDeDominio.validacao(
            "Sessão ativa deve terminar com um intervalo de trabalho aberto.");
      }
    } else if (status == StatusSessao.PAUSADA) {
      if (ultimo.tipo() != TipoIntervalo.PAUSA || !ultimo.aberto()) {
        throw ErroDeDominio.validacao(
            "Sessão pausada deve terminar com um intervalo de pausa aberto.");
      }
    } else if (ultimo.aberto()) {
      throw ErroDeDominio.validacao("Sessão encerrada não pode ter intervalo aberto.");
    }
  }

  public static SessaoFoco iniciar(
      UUID id, UUID tarefaId, Instant agora, UUID idPrimeiroIntervalo) {
    Objects.requireNonNull(agora, "agora");
    List<IntervaloSessao> intervalos =
        List.of(new IntervaloSessao(idPrimeiroIntervalo, TipoIntervalo.TRABALHO, agora, null));
    return new SessaoFoco(id, tarefaId, StatusSessao.ATIVA, agora, null, intervalos, 0);
  }

  public SessaoFoco pausar(Instant agora, UUID idIntervaloPausa) {
    Objects.requireNonNull(agora, "agora");
    if (status != StatusSessao.ATIVA) {
      throw ErroDeDominio.conflito("Só é possível pausar uma sessão ativa.");
    }
    IntervaloSessao trabalhoAberto = intervalos.getLast();
    if (agora.isBefore(trabalhoAberto.inicioEm())) {
      throw ErroDeDominio.validacao(
          "A pausa não pode começar antes do início do intervalo de trabalho.");
    }
    List<IntervaloSessao> novos = new ArrayList<>(intervalos);
    novos.set(novos.size() - 1, trabalhoAberto.encerrarEm(agora));
    novos.add(new IntervaloSessao(idIntervaloPausa, TipoIntervalo.PAUSA, agora, null));
    return new SessaoFoco(id, tarefaId, StatusSessao.PAUSADA, iniciadaEm, null, novos, versao + 1);
  }

  public SessaoFoco retomar(Instant agora, UUID idIntervaloRetomada) {
    Objects.requireNonNull(agora, "agora");
    if (status != StatusSessao.PAUSADA) {
      throw ErroDeDominio.conflito("Só é possível retomar uma sessão pausada.");
    }
    IntervaloSessao pausaAberta = intervalos.getLast();
    if (agora.isBefore(pausaAberta.inicioEm())) {
      throw ErroDeDominio.validacao("A retomada não pode começar antes do início da pausa.");
    }
    List<IntervaloSessao> novos = new ArrayList<>(intervalos);
    novos.set(novos.size() - 1, pausaAberta.encerrarEm(agora));
    novos.add(new IntervaloSessao(idIntervaloRetomada, TipoIntervalo.TRABALHO, agora, null));
    return new SessaoFoco(id, tarefaId, StatusSessao.ATIVA, iniciadaEm, null, novos, versao + 1);
  }

  /** Idempotente: encerrar uma sessão já encerrada devolve a própria sessão, sem nova versão. */
  public SessaoFoco encerrar(Instant agora) {
    Objects.requireNonNull(agora, "agora");
    if (status == StatusSessao.ENCERRADA) {
      return this;
    }
    IntervaloSessao aberto = intervalos.getLast();
    if (agora.isBefore(aberto.inicioEm())) {
      throw ErroDeDominio.validacao(
          "O encerramento não pode acontecer antes do início do intervalo aberto.");
    }
    List<IntervaloSessao> novos = new ArrayList<>(intervalos);
    novos.set(novos.size() - 1, aberto.encerrarEm(agora));
    return new SessaoFoco(
        id, tarefaId, StatusSessao.ENCERRADA, iniciadaEm, agora, novos, versao + 1);
  }

  /** Soma dos intervalos de trabalho; pausas são descontadas e o resultado nunca é negativo. */
  public Duration duracaoTrabalhada(Instant agora) {
    Duration total = Duration.ZERO;
    for (IntervaloSessao intervalo : intervalos) {
      total = total.plus(intervalo.duracaoTrabalho(agora));
    }
    return total;
  }

  /**
   * Tempo trabalhado (sem pausas) da sessão que cai dentro da janela [inicioJanela, fimJanela).
   * Usado pelos indicadores diários; intervalos que cruzam a meia-noite são recortados por dia.
   */
  public Duration duracaoTrabalhadaEntre(Instant inicioJanela, Instant fimJanela, Instant agora) {
    Duration total = Duration.ZERO;
    for (IntervaloSessao intervalo : intervalos) {
      total = total.plus(intervalo.duracaoTrabalhoEntre(inicioJanela, fimJanela, agora));
    }
    return total;
  }

  public boolean aberta() {
    return status != StatusSessao.ENCERRADA;
  }
}
