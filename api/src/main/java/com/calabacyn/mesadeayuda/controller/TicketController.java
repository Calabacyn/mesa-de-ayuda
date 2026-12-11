package com.calabacyn.mesadeayuda.controller;

import com.calabacyn.mesadeayuda.dto.*;
import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;
import com.calabacyn.mesadeayuda.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public List<TicketSummary> list(@RequestParam(required = false) TicketStatus status,
                                    @RequestParam(required = false) Priority priority,
                                    @RequestParam(required = false) Category category,
                                    @RequestParam(required = false) String assignee,
                                    @RequestParam(defaultValue = "false") boolean breachedOnly) {
        return ticketService.list(new TicketFilter(status, priority, category, assignee, breachedOnly));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketSummary create(@Valid @RequestBody CreateTicketRequest request) {
        return ticketService.create(request);
    }

    @GetMapping("/{id}")
    public TicketDetail get(@PathVariable Long id) {
        return ticketService.get(id);
    }

    @PatchMapping("/{id}")
    public TicketSummary update(@PathVariable Long id, @RequestBody UpdateTicketRequest request) {
        return ticketService.update(id, request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('AGENT')")
    public TicketSummary assign(@PathVariable Long id, @RequestBody(required = false) AssignRequest request) {
        return ticketService.assign(id, request);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse comment(@PathVariable Long id, @Valid @RequestBody CommentRequest request) {
        return ticketService.comment(id, request);
    }
}
