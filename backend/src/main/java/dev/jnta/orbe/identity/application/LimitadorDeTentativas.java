package dev.jnta.orbe.identity.application;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;

/**
 * Limite de tentativas de login por usuário, em memória (uso pessoal, um processo). Regra: 5 falhas
 * em uma janela de 5 minutos bloqueiam por 1 minuto. O mapa tem limite de chaves (LRU aproximado
 * por atualização) e remove entradas expiradas a cada falha, para que nomes arbitrários enviados
 * pelo cliente não façam a memória crescer sem limite.
 */
public final class LimitadorDeTentativas {

  private static final int MAXIMO_TENTATIVAS = 5;
  private static final Duration JANELA = Duration.ofMinutes(5);
  private static final Duration BLOQUEIO = Duration.ofMinutes(1);
  static final int MAXIMO_CHAVES_PADRAO = 1_024;
  static final int TAMANHO_MAXIMO_CHAVE = 120;

  private final int maximoChaves;
  private final Map<String, Estado> estados = new ConcurrentHashMap<>();

  public LimitadorDeTentativas() {
    this(MAXIMO_CHAVES_PADRAO);
  }

  LimitadorDeTentativas(int maximoChaves) {
    if (maximoChaves < 1) {
      throw new IllegalArgumentException("O limite de chaves deve ser pelo menos 1.");
    }
    this.maximoChaves = maximoChaves;
  }

  public synchronized boolean estaBloqueado(String chave, Instant agora) {
    String normalizada = normalizarChave(chave);
    Estado estado = estados.get(normalizada);
    if (estado == null) {
      return false;
    }
    if (!agora.isBefore(estado.expiraEm())) {
      estados.remove(normalizada, estado);
      return false;
    }
    return estado.bloqueadoAte() != null && agora.isBefore(estado.bloqueadoAte());
  }

  public synchronized void registrarFalha(String chave, Instant agora) {
    String normalizada = normalizarChave(chave);
    limparExpiradas(agora);
    garantirCapacidade(normalizada);
    estados.compute(
        normalizada,
        (ignorada, atual) -> {
          if (atual == null
              || !agora.isBefore(atual.fimJanela())
              || (atual.bloqueadoAte() != null && !agora.isBefore(atual.bloqueadoAte()))) {
            return new Estado(1, null, agora.plus(JANELA), agora);
          }
          int falhas = atual.falhas() + 1;
          Instant bloqueadoAte = falhas >= MAXIMO_TENTATIVAS ? agora.plus(BLOQUEIO) : null;
          return new Estado(falhas, bloqueadoAte, atual.fimJanela(), agora);
        });
  }

  public synchronized void limpar(String chave) {
    estados.remove(normalizarChave(chave));
  }

  synchronized int quantidadeDeChaves() {
    return estados.size();
  }

  private void limparExpiradas(Instant agora) {
    List<String> expiradas = new ArrayList<>();
    for (Map.Entry<String, Estado> entrada : estados.entrySet()) {
      if (!agora.isBefore(entrada.getValue().expiraEm())) {
        expiradas.add(entrada.getKey());
      }
    }
    for (String chave : expiradas) {
      estados.remove(chave);
    }
  }

  private void garantirCapacidade(String chave) {
    if (estados.containsKey(chave) || estados.size() < maximoChaves) {
      return;
    }
    String maisAntiga = null;
    Instant atualizadaEm = null;
    for (Map.Entry<String, Estado> entrada : estados.entrySet()) {
      if (atualizadaEm == null || entrada.getValue().atualizadoEm().isBefore(atualizadaEm)) {
        atualizadaEm = entrada.getValue().atualizadoEm();
        maisAntiga = entrada.getKey();
      }
    }
    if (maisAntiga != null) {
      estados.remove(maisAntiga);
    }
  }

  private static String normalizarChave(String chave) {
    String normalizada = chave.trim().toLowerCase(Locale.ROOT);
    return normalizada.length() > TAMANHO_MAXIMO_CHAVE
        ? normalizada.substring(0, TAMANHO_MAXIMO_CHAVE)
        : normalizada;
  }

  private record Estado(
      int falhas, @Nullable Instant bloqueadoAte, Instant fimJanela, Instant atualizadoEm) {

    Instant expiraEm() {
      return bloqueadoAte != null && bloqueadoAte.isAfter(fimJanela) ? bloqueadoAte : fimJanela;
    }
  }
}
