package dev.jnta.orbe.tasks.application;

import dev.jnta.orbe.tasks.domain.SessaoFoco;

public record SessaoEmAndamento(SessaoFoco sessao, String tarefaTitulo, long duracaoTrabalhadaMs) {}
