package dev.jnta.orbe.shared.adapter.in;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import java.util.Map;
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
                    "Contrato público do Orbe (Tasks/Focus, Hoje, Captura textual e Estudos). Sessão em"
                        + " cookie HttpOnly; mutações exigem token CSRF no cabeçalho"
                        + " X-XSRF-TOKEN."))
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
   * OpenAPI 3.1: um $ref anulável precisa ser expresso como oneOf [$ref, null], não como {@code
   * type: null} ao lado do {@code $ref} (o Springdoc emite a forma combinada). Ajusta qualquer
   * propriedade anulável desse tipo em todos os schemas.
   */
  @Bean
  public OpenApiCustomizer ajustarReferenciasAnulaveis() {
    return openApi -> {
      Components componentes = openApi.getComponents();
      if (componentes == null || componentes.getSchemas() == null) {
        return;
      }
      for (Schema<?> schema : componentes.getSchemas().values()) {
        if (schema.getProperties() == null) {
          continue;
        }
        Map<String, Schema> propriedades = schema.getProperties();
        for (Map.Entry<String, Schema> entrada : propriedades.entrySet()) {
          Schema<?> original = entrada.getValue();
          if (original == null || original.get$ref() == null || !anulavel(original)) {
            continue;
          }
          Schema<Object> substituto = new Schema<>();
          substituto.setDescription(original.getDescription());
          Schema<Object> nulo = new Schema<>();
          nulo.addType("null");
          substituto.setOneOf(List.of(new Schema<>().$ref(original.get$ref()), nulo));
          entrada.setValue(substituto);
        }
      }
    };
  }

  private static boolean anulavel(Schema<?> schema) {
    return "null".equals(schema.getType())
        || (schema.getTypes() != null && schema.getTypes().contains("null"));
  }
}
