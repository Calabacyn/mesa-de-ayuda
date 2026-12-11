package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;

/** Cambios parciales: los campos en null no se tocan. */
public record UpdateTicketRequest(TicketStatus status, Priority priority) {
}
