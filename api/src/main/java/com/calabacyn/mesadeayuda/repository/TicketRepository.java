package com.calabacyn.mesadeayuda.repository;

import com.calabacyn.mesadeayuda.model.Ticket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"requester", "assignee"})
    List<Ticket> findAll(Specification<Ticket> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"requester", "assignee"})
    List<Ticket> findAll();
}
