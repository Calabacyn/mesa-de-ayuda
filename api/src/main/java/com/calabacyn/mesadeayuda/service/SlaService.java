package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.dto.SlaInfo;
import com.calabacyn.mesadeayuda.model.Ticket;
import com.calabacyn.mesadeayuda.model.enums.SlaStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Calcula el estado de los plazos (SLA) de un ticket.
 * Los plazos corren desde la creación y no se pausan mientras se espera al usuario (decisión de alcance).
 */
@Service
public class SlaService {

    /** Por debajo de esta fracción del plazo restante, el ticket pasa a "en riesgo". */
    static final double AT_RISK_THRESHOLD = 0.25;

    private final Clock clock;

    public SlaService(Clock clock) {
        this.clock = clock;
    }

    public SlaInfo firstResponse(Ticket ticket) {
        return evaluate(ticket.getCreatedAt(), ticket.getPriority().firstResponseTarget(),
                firstNonNull(ticket.getFirstResponseAt(), ticket.getClosedAt()));
    }

    public SlaInfo resolution(Ticket ticket) {
        return evaluate(ticket.getCreatedAt(), ticket.getPriority().resolutionTarget(),
                firstNonNull(ticket.getResolvedAt(), ticket.getClosedAt()));
    }

    public boolean isBreached(Ticket ticket) {
        return firstResponse(ticket).status() == SlaStatus.BREACHED
                || resolution(ticket).status() == SlaStatus.BREACHED;
    }

    /** Un ticket cerrado sin respuesta o sin resolución (por ejemplo, un duplicado) deja de correr al cerrarse. */
    private static Instant firstNonNull(Instant a, Instant b) {
        return a != null ? a : b;
    }

    SlaInfo evaluate(Instant start, Duration target, Instant achievedAt) {
        Instant dueAt = start.plus(target);
        if (achievedAt != null) {
            SlaStatus status = achievedAt.isAfter(dueAt) ? SlaStatus.BREACHED : SlaStatus.MET;
            return new SlaInfo(dueAt, status, Duration.between(achievedAt, dueAt).toMinutes());
        }
        Duration remaining = Duration.between(Instant.now(clock), dueAt);
        SlaStatus status;
        if (remaining.isNegative() || remaining.isZero()) {
            status = SlaStatus.BREACHED;
        } else if (remaining.toMillis() < target.toMillis() * AT_RISK_THRESHOLD) {
            status = SlaStatus.AT_RISK;
        } else {
            status = SlaStatus.ON_TRACK;
        }
        return new SlaInfo(dueAt, status, remaining.toMinutes());
    }
}
