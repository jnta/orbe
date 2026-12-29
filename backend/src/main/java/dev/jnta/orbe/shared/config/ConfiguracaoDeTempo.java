package dev.jnta.orbe.shared.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relógio injetado em toda a aplicação; testes substituem por um relógio controlável. */
@Configuration
public class ConfiguracaoDeTempo {

  @Bean
  public Clock relogio() {
    return Clock.systemUTC();
  }
}
