package dev.jnta.orbe.identity.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "orbe.identity.seed")
public record PropriedadesDeSeed(String username, String password) {}
