package com.jkservice.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
    name = "Bearer Authentication",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "Enter the JWT access token returned by the login endpoint")
public class OpenAPIConfig {

  @Bean
  public OpenAPI jkservicesOpenAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("JKServices API")
                .description(
                    "REST APIs for JKServices business and agricultural work management platform.")
                .version("v1"))
        .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"));
  }
}
