package com.hemonet.center.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS: de momento el frontend llama directamente a cada centro.
 * Si se decide poner Node-RED como proxy, esta configuración puede desaparecer.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CenterProperties center;

    public WebConfig(CenterProperties center) {
        this.center = center;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(center.allowedOrigins().toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }
}
