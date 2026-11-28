package com.springmvc1.config;

import com.springmvc1.security.ApiKeyAuthenticationFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadata for the generated OpenAPI spec ({@code /v3/api-docs}) and Swagger UI ({@code /swagger-ui.html}).
 */
@Configuration
public class OpenApiConfig {
    /** Name that endpoints reference in {@code @SecurityRequirement}. */
    public static final String API_KEY_SCHEME = "apiKey";

    @Bean
    OpenAPI orderApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Order API")
                        .version("v1")
                        .description("""
                                Create, read, update and delete customer orders.

                                Reads are public. Creating, updating and deleting need an API key in the \
                                `X-API-Key` header: click **Authorize** and enter your key to try them here.""")
                        .license(new License().name("Source on GitHub")
                                .url("https://github.com/kotraphani8/SpringMVC1")))
                .components(new Components()
                        .addSecuritySchemes(API_KEY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(ApiKeyAuthenticationFilter.HEADER)
                                .description("A key listed in the server's ORDER_API_KEYS setting")));
    }
}
