package dev.jnta.orbe.capture.application.port.out;

import dev.jnta.orbe.capture.domain.ItemInterpretado;
import java.util.List;

/**
 * Porta de saída para interpretação de texto em português em itens de captura. O núcleo não depende
 * de IA nem de rede: o adapter padrão é determinístico; um adapter com modelo externo pode ser
 * plugado atrás desta porta sem alterar domínio/aplicação.
 */
public interface InterpretadorDeCaptura {

  /** Interpreta o texto original e devolve itens; lista vazia quando nada é reconhecido. */
  List<ItemInterpretado> interpretar(String texto);
}
