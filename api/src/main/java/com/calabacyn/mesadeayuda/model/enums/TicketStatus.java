package com.calabacyn.mesadeayuda.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida del ticket: Abierto → En curso → Esperando al usuario → Resuelto → Cerrado.
 */
public enum TicketStatus {

    OPEN,
    IN_PROGRESS,
    WAITING_USER,
    RESOLVED,
    CLOSED;

    /** Transiciones que puede hacer un agente. */
    public Set<TicketStatus> agentTransitions() {
        return switch (this) {
            case OPEN -> EnumSet.of(IN_PROGRESS, RESOLVED, CLOSED);
            case IN_PROGRESS -> EnumSet.of(WAITING_USER, RESOLVED);
            case WAITING_USER -> EnumSet.of(IN_PROGRESS, RESOLVED);
            case RESOLVED -> EnumSet.of(IN_PROGRESS, CLOSED);
            case CLOSED -> EnumSet.noneOf(TicketStatus.class);
        };
    }

    /** Transiciones que puede hacer quien abrió el ticket: confirmar la solución o reabrirlo. */
    public Set<TicketStatus> requesterTransitions() {
        return this == RESOLVED ? EnumSet.of(CLOSED, IN_PROGRESS) : EnumSet.noneOf(TicketStatus.class);
    }

    public boolean isActive() {
        return this == OPEN || this == IN_PROGRESS || this == WAITING_USER;
    }
}
