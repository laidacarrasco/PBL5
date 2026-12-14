package com.hemonet.center;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * API de un centro de transfusión. Todos los centros ejecutan esta misma aplicación;
 * cada uno se distingue por su configuración (hemonet.center.*).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CenterApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(CenterApiApplication.class, args);
    }
}
