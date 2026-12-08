package eus.mondragon.hemonet.error;

import java.time.Instant;
import java.util.List;

/** The single error format returned by every endpoint. {@code details} is empty unless validation failed. */
public record ApiError(Instant timestamp, int status, String error, String message, String path,
                       List<ErrorDetail> details) { }
