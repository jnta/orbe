package dev.jnta.orbe.today.application.port.out;

import dev.jnta.orbe.today.domain.Compromisso;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface CompromissoRepositorio {

  void inserir(Compromisso compromisso);

  List<Compromisso> listarPorDia(LocalDate dia);

  boolean remover(UUID id);
}
