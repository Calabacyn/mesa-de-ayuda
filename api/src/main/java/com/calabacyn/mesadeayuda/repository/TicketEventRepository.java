package com.calabacyn.mesadeayuda.repository;

import com.calabacyn.mesadeayuda.model.TicketEvent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketEventRepository extends JpaRepository<TicketEvent, Long> {

    @EntityGraph(attributePaths = "actor")
    List<TicketEvent> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
