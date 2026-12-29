package dev.jnta.orbe.identity.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;

/** Limite simples de tentativas de login por usuário, em memória (uso pessoal, um processo). */
public final class LimitadorDeTentativas {

  private static final int MAXIMO_TENTATIVAS = 5;
  private static final Duration JANELA = Duration.ofMinutes(5);
  private static final Duration BLOQUEIO = Duration.ofMinutes(1);

  private final Map<String, Estado> estados = new ConcurrentHashMap<>();

  public boolean estaBloqueado(String chave, Instant agora) {
    Estado estado = estados.get(chave);
    return estado != null && estado.bloqueadoAte() != null && agora.isBefore(estado.bloqueadoAte());
  }

  public void registrarFalha(String chave, Instant agora) {
    estados.compute(
        chave,
        (ignorada, atual) -> {
          if (atual == null
              || !agora.isBefore(atual.fimJanela())
              || (atual.bloqueadoAte() != null && !agora.isBefore(atual.bloqueadoAte()))) {
            return new Estado(1, null, agora.plus(JANELA));
          }
          int falhas = atual.falhas() + 1;
          Instant bloqueadoAte = falhas >= MAXIMO_TENTATIVAS ? agora.plus(BLOQUEIO) : null;
          return new Estado(falhas, bloqueadoAte, atual.fimJanela());
        });
  }

  public void limpar(String chave) {
    estados.remove(chave);
  }

  private record Estado(int falhas, @Nullable Instant bloqueadoAte, Instant fimJanela) {}
}
