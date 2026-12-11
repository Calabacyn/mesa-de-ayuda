package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.enums.TicketStatus;

import java.util.List;
import java.util.Set;

public record TicketDetail(
        TicketSummary ticket,
        String description,
        List<CommentResponse> comments,
        List<EventResponse> events,
        Set<TicketStatus> allowedTransitions) {
}
