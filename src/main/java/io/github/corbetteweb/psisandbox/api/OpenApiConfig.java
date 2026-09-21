package io.github.corbetteweb.psisandbox.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "PSI Sandbox API",
                version = "0.1",
                description = "Walking-skeleton API for Java/Spring learning"))
public class OpenApiConfig {
}
