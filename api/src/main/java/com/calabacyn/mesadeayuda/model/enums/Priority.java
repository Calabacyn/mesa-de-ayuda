package com.calabacyn.mesadeayuda.model.enums;

import java.time.Duration;

/**
 * Prioridad del ticket. Cada una define los plazos máximos (SLA) de primera respuesta y de resolución.
 */
public enum Priority {

    CRITICAL(Duration.ofHours(1), Duration.ofHours(4)),
    HIGH(Duration.ofHours(4), Duration.ofDays(1)),
    MEDIUM(Duration.ofDays(1), Duration.ofDays(3)),
    LOW(Duration.ofDays(2), Duration.ofDays(5));

    private final Duration firstResponseTarget;
    private final Duration resolutionTarget;

    Priority(Duration firstResponseTarget, Duration resolutionTarget) {
        this.firstResponseTarget = firstResponseTarget;
        this.resolutionTarget = resolutionTarget;
    }

    public Duration firstResponseTarget() {
        return firstResponseTarget;
    }

    public Duration resolutionTarget() {
        return resolutionTarget;
    }
}
