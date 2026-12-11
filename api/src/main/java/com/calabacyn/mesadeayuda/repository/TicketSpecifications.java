package com.calabacyn.mesadeayuda.repository;

import com.calabacyn.mesadeayuda.model.Ticket;
import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;
import org.springframework.data.jpa.domain.Specification;

/** Filtros combinables para la cola de tickets. */
public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> requestedBy(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("requester").get("id"), userId);
    }

    public static Specification<Ticket> hasStatus(TicketStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Ticket> hasPriority(Priority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<Ticket> hasCategory(Category category) {
        return (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    public static Specification<Ticket> assignedTo(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("assignee").get("id"), userId);
    }

    public static Specification<Ticket> unassigned() {
        return (root, query, cb) -> cb.isNull(root.get("assignee"));
    }
}
