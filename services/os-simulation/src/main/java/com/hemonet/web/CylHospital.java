package com.hemonet.web;

import java.util.List;

/**
 * Un hospital de Castilla y León y la provincia a la que pertenece.
 * Los nombres son los mismos que usa la web (frontend/js/config.js), para que
 * cada hospital vea sus solicitudes en la pantalla «Hospital».
 */
public record CylHospital(String provinceId, String provinceName, String name) {

    public static final List<CylHospital> ALL = List.of(
            new CylHospital("avila", "Ávila", "Complejo Asistencial de Ávila"),
            new CylHospital("burgos", "Burgos", "Complejo Asistencial Universitario de Burgos"),
            new CylHospital("burgos", "Burgos", "Hospital Santiago Apóstol (Miranda de Ebro)"),
            new CylHospital("burgos", "Burgos", "Hospital Santos Reyes (Aranda de Duero)"),
            new CylHospital("leon", "León", "Complejo Asistencial Universitario de León"),
            new CylHospital("leon", "León", "Hospital El Bierzo"),
            new CylHospital("palencia", "Palencia", "Complejo Asistencial Universitario de Palencia"),
            new CylHospital("salamanca", "Salamanca", "Complejo Asistencial Universitario de Salamanca"),
            new CylHospital("segovia", "Segovia", "Complejo Asistencial de Segovia"),
            new CylHospital("soria", "Soria", "Complejo Asistencial de Soria"),
            new CylHospital("valladolid", "Valladolid", "Hospital Clínico Universitario de Valladolid"),
            new CylHospital("valladolid", "Valladolid", "Hospital Universitario Río Hortega"),
            new CylHospital("valladolid", "Valladolid", "Hospital de Medina del Campo"),
            new CylHospital("zamora", "Zamora", "Complejo Asistencial de Zamora"));

    /** Orden de las provincias = orden de los puertos 8101…8109 en docker-compose. */
    public static final List<String> PROVINCE_IDS = List.of(
            "avila", "burgos", "leon", "palencia", "salamanca", "segovia", "soria", "valladolid", "zamora");
}
