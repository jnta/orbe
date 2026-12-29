package dev.jnta.orbe.shared.adapter.in;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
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

  /**
   * OpenAPI 3.1: um $ref anulável é expresso como oneOf [$ref, null], e não como {@code type: null}
   * ao lado do {@code $ref}. Ajusta o campo {@code SessaoAtivaResposta.sessao}, que é {@code null}
   * quando não há sessão aberta.
   */
  @Bean
  public OpenApiCustomizer ajustarSessaoAnulavel() {
    return openApi -> {
      Components componentes = openApi.getComponents();
      if (componentes == null || componentes.getSchemas() == null) {
        return;
      }
      Schema<?> schema = componentes.getSchemas().get("SessaoAtivaResposta");
      if (schema == null || schema.getProperties() == null) {
        return;
      }
      Object propriedade = schema.getProperties().get("sessao");
      if (!(propriedade instanceof Schema<?> original)) {
        return;
      }
      Schema<Object> anulavel = new Schema<>();
      anulavel.setDescription(original.getDescription());
      Schema<Object> nulo = new Schema<>();
      nulo.addType("null");
      anulavel.setOneOf(
          List.of(new Schema<>().$ref("#/components/schemas/SessaoFocoResposta"), nulo));
      schema.getProperties().put("sessao", anulavel);
    };
  }
}
