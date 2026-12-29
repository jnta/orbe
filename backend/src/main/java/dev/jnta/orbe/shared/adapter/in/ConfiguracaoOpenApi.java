package dev.jnta.orbe.shared.adapter.in;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracaoOpenApi {

  public static final String ESQUEMA_COOKIE = "cookieAuth";

  @Bean
  public OpenAPI orbeOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Orbe API")
                .version("v1")
                .description(
                    "Contrato público do Orbe (walking skeleton Tasks/Focus). Sessão em cookie"
                        + " HttpOnly; mutações exigem token CSRF no cabeçalho X-XSRF-TOKEN."))
        .components(
            new Components()
                .addSecuritySchemes(
                    ESQUEMA_COOKIE,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("JSESSIONID")));
  }
}
