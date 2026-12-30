package dev.jnta.orbe.study;

import java.util.Optional;

/** API pública de consultas do módulo {@code study} para outros módulos. */
public interface ConsultasDeEstudos {

  /**
   * Primeiro item de estudo ativo (não removido, aberto ou concluído) cujo título normalizado por
   * trim e caixa é igual ao informado. Usada pela captura para sinalizar possíveis duplicatas.
   */
  Optional<EstudoResumo> buscarPorTituloSemelhante(String titulo);
}
