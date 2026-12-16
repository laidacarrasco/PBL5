package com.hemonet.center;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * API de un centro de transfusión. Todos los centros ejecutan esta misma aplicación;
 * cada uno se distingue por su configuración (hemonet.center.*).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling // latido al registry de Node-RED (config/RegistryClient)
public class CenterApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(CenterApiApplication.class, args);
    }
}
