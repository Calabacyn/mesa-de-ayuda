package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;

import java.time.Instant;

public record TicketSummary(
        Long id,
        String title,
        Category category,
        Priority priority,
        TicketStatus status,
        UserResponse requester,
        UserResponse assignee,
        Instant createdAt,
        SlaInfo firstResponseSla,
        SlaInfo resolutionSla) {
}
