package dev.jnta.orbe.arquitetura;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jnta.orbe.OrbeApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithTest {

  @Test
  void modulosRespeitamFronteirasSemCiclos() {
    ApplicationModules modulos = ApplicationModules.of(OrbeApplication.class);

    modulos.verify();
    assertThat(modulos.stream().map(module -> module.getDisplayName()).toList())
        .contains("Identity", "Tasks", "Today", "Capture", "Study", "Shared");
  }
}
