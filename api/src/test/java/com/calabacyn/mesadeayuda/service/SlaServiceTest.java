package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.dto.SlaInfo;
import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.model.Ticket;
import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.Role;
import com.calabacyn.mesadeayuda.model.enums.SlaStatus;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class SlaServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private final SlaService sla = new SlaService(Clock.fixed(NOW, ZoneOffset.UTC));
    private final AppUser requester = new AppUser("Ana", "ana@demo.com", "x", Role.USER);

    private Ticket ticket(Priority priority, Duration age) {
        return new Ticket("t", "d", Category.SOFTWARE, priority, requester, NOW.minus(age));
    }

    @Test
    void ticketRecienCreadoEstaEnPlazo() {
        SlaInfo info = sla.firstResponse(ticket(Priority.HIGH, Duration.ofMinutes(30)));

        assertThat(info.status()).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(info.dueAt()).isEqualTo(NOW.plus(Duration.ofMinutes(210)));
        assertThat(info.minutesRemaining()).isEqualTo(210);
    }

    @Test
    void quedaMenosDelVeinticincoPorCientoEstaEnRiesgo() {
        // CRITICAL: 60 min para responder; a los 50 min quedan 10 (< 15)
        assertThat(sla.firstResponse(ticket(Priority.CRITICAL, Duration.ofMinutes(50))).status())
                .isEqualTo(SlaStatus.AT_RISK);
    }

    @Test
    void plazoPasadoSinRespuestaEstaVencido() {
        SlaInfo info = sla.firstResponse(ticket(Priority.CRITICAL, Duration.ofMinutes(90)));

        assertThat(info.status()).isEqualTo(SlaStatus.BREACHED);
        assertThat(info.minutesRemaining()).isEqualTo(-30);
    }

    @Test
    void respuestaATiempoCumpleElPlazoAunqueDespuesPaseElTiempo() {
        Ticket t = ticket(Priority.CRITICAL, Duration.ofHours(10));
        t.setFirstResponseAt(t.getCreatedAt().plus(Duration.ofMinutes(20)));

        SlaInfo info = sla.firstResponse(t);

        assertThat(info.status()).isEqualTo(SlaStatus.MET);
        assertThat(info.minutesRemaining()).isEqualTo(40);
    }

    @Test
    void respuestaTardiaQuedaComoVencida() {
        Ticket t = ticket(Priority.HIGH, Duration.ofDays(2));
        t.setFirstResponseAt(t.getCreatedAt().plus(Duration.ofHours(5)));

        assertThat(sla.firstResponse(t).status()).isEqualTo(SlaStatus.BREACHED);
    }

    @Test
    void ticketCerradoSinResolverDejaDeCorrerAlCerrarse() {
        Ticket t = ticket(Priority.LOW, Duration.ofDays(30));
        t.setClosedAt(t.getCreatedAt().plus(Duration.ofHours(1)));

        assertThat(sla.resolution(t).status()).isEqualTo(SlaStatus.MET);
        assertThat(sla.isBreached(t)).isFalse();
    }

    @Test
    void cadaPrioridadTieneSusPlazos() {
        assertThat(Priority.CRITICAL.resolutionTarget()).isEqualTo(Duration.ofHours(4));
        assertThat(Priority.HIGH.resolutionTarget()).isEqualTo(Duration.ofDays(1));
        assertThat(Priority.MEDIUM.firstResponseTarget()).isEqualTo(Duration.ofDays(1));
        assertThat(Priority.LOW.resolutionTarget()).isEqualTo(Duration.ofDays(5));
    }
}
