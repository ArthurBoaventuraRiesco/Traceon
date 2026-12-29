package traceon.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Traceon API", version = "0.0.1-SNAPSHOT",
        description = "Transforming logs into answers. Log analysis, diagnostics and history."))
public class OpenApiConfig {
}
