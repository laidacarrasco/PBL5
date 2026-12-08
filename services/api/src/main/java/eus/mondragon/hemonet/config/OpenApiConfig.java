package eus.mondragon.hemonet.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "HemoNet Centre API",
        description = "REST API of a centre in the HemoNet regional blood bank network: "
                + "blood units, available stock and hospital requests.",
        version = "0.1.0"))
public class OpenApiConfig { }
