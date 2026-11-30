package com.gestor_tareas_backend.util;

import java.time.Duration;
import java.time.Instant;

// Reglas para fechas enviadas por el cliente (acciones hechas sin conexion).
public final class ClientTime {

    // Tolerancia por diferencia entre el reloj del navegador y el del servidor.
    public static final Duration CLOCK_SKEW = Duration.ofMinutes(5);

    private ClientTime() {
    }

    // true si la fecha esta dentro de [notBefore, now + CLOCK_SKEW].
    public static boolean isWithin(Instant value, Instant notBefore, Instant now) {
        return !value.isBefore(notBefore) && !value.isAfter(now.plus(CLOCK_SKEW));
    }
}
