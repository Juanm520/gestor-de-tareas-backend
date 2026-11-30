package com.gestor_tareas_backend.util;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

// Rango [from, to) de instantes que cubre dias locales de una zona horaria.
public record DayRange(Instant from, Instant to) {

    // Desde ayer 00:00 hasta mañana 00:00 (excluido) en la zona indicada.
    // atStartOfDay respeta cambios de horario (no siempre son 24 h exactas).
    public static DayRange yesterdayAndToday(Clock clock, ZoneId zone) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        return new DayRange(
                today.minusDays(1).atStartOfDay(zone).toInstant(),
                today.plusDays(1).atStartOfDay(zone).toInstant());
    }
}
