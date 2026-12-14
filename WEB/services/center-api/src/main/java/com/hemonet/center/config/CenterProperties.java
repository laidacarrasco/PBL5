package com.hemonet.center.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Identidad del nodo. Cada nodo es el banco de sangre de los hospitales de una provincia
 * de Castilla y León. Se configura con variables de entorno, p. ej.
 * HEMONET_CENTER_ID=zamora, HEMONET_CENTER_NAME="Banco de sangre de Zamora", HEMONET_CENTER_PROVINCE=Zamora.
 *
 * @param id             identificador corto (minúsculas, sin tildes)
 * @param name           nombre para mostrar
 * @param province       provincia tal como aparece en los datos de referencia (F01/F16)
 * @param allowedOrigins orígenes del frontend permitidos (CORS)
 */
@ConfigurationProperties(prefix = "hemonet.center")
public record CenterProperties(String id, String name, String province, List<String> allowedOrigins) {
}
