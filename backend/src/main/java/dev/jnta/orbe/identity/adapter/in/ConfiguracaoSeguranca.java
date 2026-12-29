package dev.jnta.orbe.identity.adapter.in;

import dev.jnta.orbe.identity.application.LimitadorDeTentativas;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
public class ConfiguracaoSeguranca {

  private static final String[] ROTAS_PUBLICAS = {
    "/api/v1/auth/session",
    "/api/v1/auth/login",
    "/api/v1/auth/logout",
    "/actuator/health",
    "/actuator/health/**",
    "/v3/api-docs",
    "/v3/api-docs/**",
    "/swagger-ui.html",
    "/swagger-ui/**",
    "/error"
  };

  @Bean
  public PasswordEncoder codificadorDeSenha() {
    return new Argon2PasswordEncoder(16, 32, 1, 1 << 14, 2);
  }

  @Bean
  public LimitadorDeTentativas limitadorDeTentativas() {
    return new LimitadorDeTentativas();
  }

  @Bean
  public AuthenticationManager gerenciadorDeAutenticacao(
      UsuarioUserDetailsService detalhesDeUsuario, PasswordEncoder codificador) {
    DaoAuthenticationProvider provedor = new DaoAuthenticationProvider(detalhesDeUsuario);
    provedor.setPasswordEncoder(codificador);
    return new ProviderManager(provedor);
  }

  @Bean
  public SecurityFilterChain cadeiaDeSeguranca(HttpSecurity http, ObjectMapper mapper)
      throws Exception {
    CookieCsrfTokenRepository repositorioCsrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
    repositorioCsrf.setCookiePath("/");

    http.csrf(csrf ->
            csrf.csrfTokenRepository(repositorioCsrf)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
        .authorizeHttpRequests(autorizacao ->
            autorizacao.requestMatchers(ROTAS_PUBLICAS).permitAll().anyRequest().authenticated())
        .securityContext(contexto ->
            contexto.securityContextRepository(new HttpSessionSecurityContextRepository()))
        .exceptionHandling(excecoes ->
            excecoes
                .authenticationEntryPoint((requisicao, resposta, excecao) ->
                    escreverProblema(
                        mapper,
                        requisicao,
                        resposta,
                        HttpStatus.UNAUTHORIZED,
                        "Não autenticado",
                        "Autenticação necessária."))
                .accessDeniedHandler((requisicao, resposta, excecao) ->
                    escreverProblema(
                        mapper,
                        requisicao,
                        resposta,
                        HttpStatus.FORBIDDEN,
                        "Acesso negado",
                        "Requisição não autorizada.")));
    return http.build();
  }

  private static void escreverProblema(
      ObjectMapper mapper,
      HttpServletRequest requisicao,
      HttpServletResponse resposta,
      HttpStatus status,
      String titulo,
      String detalhe)
      throws IOException {
    Map<String, Object> corpo = new LinkedHashMap<>();
    corpo.put("type", "about:blank");
    corpo.put("title", titulo);
    corpo.put("status", status.value());
    corpo.put("detail", detalhe);
    corpo.put("instance", requisicao.getRequestURI());
    resposta.setStatus(status.value());
    resposta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
    mapper.writeValue(resposta.getWriter(), corpo);
  }
}
