package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;

/**
 * Filtros de la cola. assignee acepta "me", "unassigned" o el id de un agente.
 * breachedOnly deja solo los tickets activos con algún plazo vencido.
 */
public record TicketFilter(TicketStatus status, Priority priority, Category category, String assignee, boolean breachedOnly) {
}
