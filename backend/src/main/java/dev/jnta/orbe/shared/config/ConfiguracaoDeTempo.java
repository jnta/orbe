package dev.jnta.orbe.shared.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relógio e fuso injetados na aplicação; testes substituem o relógio por um controlável. */
@Configuration
public class ConfiguracaoDeTempo {

  @Bean
  public Clock relogio() {
    return Clock.systemUTC();
  }

  @Bean
  public ZoneId fusoHorario(@Value("${orbe.tempo.fuso:America/Sao_Paulo}") String fuso) {
    return ZoneId.of(fuso);
  }
}
