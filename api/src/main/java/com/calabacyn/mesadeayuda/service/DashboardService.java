package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.dto.DashboardResponse;
import com.calabacyn.mesadeayuda.model.Ticket;
import com.calabacyn.mesadeayuda.model.enums.SlaStatus;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;
import com.calabacyn.mesadeayuda.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Indicadores para el tablero del agente. Se calculan en memoria: el volumen de la demo es chico. */
@Service
public class DashboardService {

    private final TicketRepository tickets;
    private final SlaService sla;

    public DashboardService(TicketRepository tickets, SlaService sla) {
        this.tickets = tickets;
        this.sla = sla;
    }

    @Transactional(readOnly = true)
    public DashboardResponse summary() {
        List<Ticket> all = tickets.findAll();
        List<Ticket> active = all.stream().filter(t -> t.getStatus().isActive()).toList();

        return new DashboardResponse(
                count(all, TicketStatus.OPEN),
                count(all, TicketStatus.IN_PROGRESS),
                count(all, TicketStatus.WAITING_USER),
                active.stream().filter(sla::isBreached).count(),
                averageMinutes(all, Ticket::getFirstResponseAt),
                averageMinutes(all, Ticket::getResolvedAt),
                compliance(all.stream().filter(t -> t.getFirstResponseAt() != null).map(sla::firstResponse).map(i -> i.status()).toList()),
                compliance(all.stream().filter(t -> t.getResolvedAt() != null).map(sla::resolution).map(i -> i.status()).toList()),
                group(active, t -> t.getCategory().name()),
                group(active, t -> t.getPriority().name()));
    }

    private static long count(List<Ticket> tickets, TicketStatus status) {
        return tickets.stream().filter(t -> t.getStatus() == status).count();
    }

    private static Double averageMinutes(List<Ticket> tickets, Function<Ticket, Instant> end) {
        OptionalDouble avg = tickets.stream()
                .filter(t -> end.apply(t) != null)
                .mapToLong(t -> Duration.between(t.getCreatedAt(), end.apply(t)).toMinutes())
                .average();
        return avg.isPresent() ? Math.round(avg.getAsDouble() * 10) / 10.0 : null;
    }

    /** Porcentaje de plazos cumplidos sobre los ya medidos (0–100). */
    private static double compliance(List<SlaStatus> statuses) {
        if (statuses.isEmpty()) {
            return 100.0;
        }
        long met = statuses.stream().filter(s -> s == SlaStatus.MET).count();
        return Math.round(met * 1000.0 / statuses.size()) / 10.0;
    }

    private static Map<String, Long> group(List<Ticket> tickets, Function<Ticket, String> key) {
        return tickets.stream().collect(Collectors.groupingBy(key, LinkedHashMap::new, Collectors.counting()));
    }
}
