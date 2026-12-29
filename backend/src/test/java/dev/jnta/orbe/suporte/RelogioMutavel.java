package dev.jnta.orbe.suporte;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Relógio controlável para testes de integração: instantes determinísticos, sem sleep. */
public final class RelogioMutavel extends Clock {

  private Instant instante;

  public RelogioMutavel(Instant inicial) {
    this.instante = inicial;
  }

  public void definir(Instant novo) {
    this.instante = novo;
  }

  public void avancar(Duration duracao) {
    this.instante = this.instante.plus(duracao);
  }

  @Override
  public ZoneId getZone() {
    return ZoneOffset.UTC;
  }

  @Override
  public Clock withZone(ZoneId zone) {
    return this;
  }

  @Override
  public Instant instant() {
    return instante;
  }
}
