package com.hemonet.center.dto;

import java.util.List;

/** Formato común de los errores que devuelve la API. */
public record ApiError(int status, String error, List<String> details) {
}
