package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.enums.SlaStatus;

import java.time.Instant;

/** Estado de un plazo: cuándo vence, cómo está y cuántos minutos quedan (negativo si ya venció). */
public record SlaInfo(Instant dueAt, SlaStatus status, long minutesRemaining) {
}
