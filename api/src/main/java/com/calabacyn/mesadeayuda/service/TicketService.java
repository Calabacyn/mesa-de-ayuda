package com.calabacyn.mesadeayuda.service;

import com.calabacyn.mesadeayuda.dto.*;
import com.calabacyn.mesadeayuda.exception.BusinessRuleException;
import com.calabacyn.mesadeayuda.exception.ForbiddenException;
import com.calabacyn.mesadeayuda.exception.NotFoundException;
import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.model.Ticket;
import com.calabacyn.mesadeayuda.model.TicketComment;
import com.calabacyn.mesadeayuda.model.TicketEvent;
import com.calabacyn.mesadeayuda.model.enums.Role;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;
import com.calabacyn.mesadeayuda.repository.AppUserRepository;
import com.calabacyn.mesadeayuda.repository.TicketCommentRepository;
import com.calabacyn.mesadeayuda.repository.TicketEventRepository;
import com.calabacyn.mesadeayuda.repository.TicketRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.calabacyn.mesadeayuda.repository.TicketSpecifications.*;

/**
 * Reglas de negocio de los tickets.
 * Un USER solo ve y opera sus propios tickets; un AGENT ve la cola completa.
 */
@Service
public class TicketService {

    private final TicketRepository tickets;
    private final TicketCommentRepository comments;
    private final TicketEventRepository events;
    private final AppUserRepository users;
    private final CurrentUserService currentUser;
    private final SlaService sla;
    private final Clock clock;

    public TicketService(TicketRepository tickets, TicketCommentRepository comments, TicketEventRepository events,
                         AppUserRepository users, CurrentUserService currentUser, SlaService sla, Clock clock) {
        this.tickets = tickets;
        this.comments = comments;
        this.events = events;
        this.users = users;
        this.currentUser = currentUser;
        this.sla = sla;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TicketSummary> list(TicketFilter filter) {
        AppUser me = currentUser.get();
        Specification<Ticket> spec = Specification.unrestricted();
        if (me.getRole() == Role.USER) {
            spec = spec.and(requestedBy(me.getId()));
        }
        if (filter.status() != null) spec = spec.and(hasStatus(filter.status()));
        if (filter.priority() != null) spec = spec.and(hasPriority(filter.priority()));
        if (filter.category() != null) spec = spec.and(hasCategory(filter.category()));
        if (filter.assignee() != null && !filter.assignee().isBlank()) {
            spec = spec.and(switch (filter.assignee()) {
                case "me" -> assignedTo(me.getId());
                case "unassigned" -> unassigned();
                default -> assignedTo(parseId(filter.assignee()));
            });
        }
        return tickets.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(t -> !filter.breachedOnly() || (t.getStatus().isActive() && sla.isBreached(t)))
                .map(this::toSummary)
                .toList();
    }

    @Transactional
    public TicketSummary create(CreateTicketRequest request) {
        AppUser me = currentUser.get();
        Ticket ticket = tickets.save(new Ticket(request.title().trim(), request.description().trim(),
                request.category(), request.priority(), me, now()));
        record(ticket, me, "created", null, TicketStatus.OPEN.name());
        return toSummary(ticket);
    }

    @Transactional(readOnly = true)
    public TicketDetail get(Long id) {
        AppUser me = currentUser.get();
        Ticket ticket = findVisible(id, me);
        List<TicketComment> visibleComments = me.getRole() == Role.AGENT
                ? comments.findByTicketIdOrderByCreatedAtAsc(id)
                : comments.findByTicketIdAndInternalFalseOrderByCreatedAtAsc(id);
        return new TicketDetail(
                toSummary(ticket),
                ticket.getDescription(),
                visibleComments.stream().map(TicketService::toResponse).toList(),
                events.findByTicketIdOrderByCreatedAtAsc(id).stream().map(TicketService::toResponse).toList(),
                allowedTransitions(ticket, me));
    }

    @Transactional
    public CommentResponse comment(Long id, CommentRequest request) {
        AppUser me = currentUser.get();
        Ticket ticket = findVisible(id, me);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("El ticket está cerrado");
        }
        boolean isAgent = me.getRole() == Role.AGENT;
        if (request.internal() && !isAgent) {
            throw new ForbiddenException("Solo los agentes pueden dejar notas internas");
        }
        TicketComment comment = comments.save(
                new TicketComment(ticket, me, request.body().trim(), request.internal(), now()));

        if (isAgent && !request.internal()) {
            // La primera respuesta pública de un agente cumple el plazo de primera respuesta.
            if (ticket.getFirstResponseAt() == null) {
                ticket.setFirstResponseAt(comment.getCreatedAt());
            }
            if (ticket.getAssignee() == null) {
                changeAssignee(ticket, me, me);
            }
            if (ticket.getStatus() == TicketStatus.OPEN) {
                changeStatus(ticket, me, TicketStatus.IN_PROGRESS);
            }
        } else if (!isAgent && ticket.getStatus() == TicketStatus.WAITING_USER) {
            // Cuando el usuario responde, el ticket vuelve a la cola del agente.
            changeStatus(ticket, me, TicketStatus.IN_PROGRESS);
        }
        return toResponse(comment);
    }

    @Transactional
    public TicketSummary assign(Long id, AssignRequest request) {
        AppUser me = requireAgent();
        Ticket ticket = find(id);
        if (!ticket.getStatus().isActive()) {
            throw new BusinessRuleException("Solo se pueden asignar tickets activos");
        }
        AppUser assignee = request == null || request.assigneeId() == null ? me
                : users.findById(request.assigneeId()).orElseThrow(() -> new NotFoundException("Agente no encontrado"));
        if (assignee.getRole() != Role.AGENT) {
            throw new BusinessRuleException("Solo se puede asignar a un agente");
        }
        changeAssignee(ticket, me, assignee);
        if (ticket.getStatus() == TicketStatus.OPEN) {
            changeStatus(ticket, me, TicketStatus.IN_PROGRESS);
        }
        return toSummary(ticket);
    }

    @Transactional
    public TicketSummary update(Long id, UpdateTicketRequest request) {
        AppUser me = currentUser.get();
        Ticket ticket = findVisible(id, me);
        if (request.priority() != null && request.priority() != ticket.getPriority()) {
            if (me.getRole() != Role.AGENT) {
                throw new ForbiddenException("Solo los agentes pueden cambiar la prioridad");
            }
            record(ticket, me, "priority", ticket.getPriority().name(), request.priority().name());
            ticket.setPriority(request.priority());
        }
        if (request.status() != null && request.status() != ticket.getStatus()) {
            if (!allowedTransitions(ticket, me).contains(request.status())) {
                throw new BusinessRuleException("No se puede pasar de " + ticket.getStatus() + " a " + request.status());
            }
            changeStatus(ticket, me, request.status());
        }
        return toSummary(ticket);
    }

    // --- reglas internas ---

    private void changeStatus(Ticket ticket, AppUser actor, TicketStatus target) {
        TicketStatus previous = ticket.getStatus();
        Instant now = now();
        switch (target) {
            case RESOLVED -> {
                ticket.setResolvedAt(now);
                if (ticket.getFirstResponseAt() == null) {
                    ticket.setFirstResponseAt(now);
                }
            }
            case CLOSED -> ticket.setClosedAt(now);
            case IN_PROGRESS -> {
                if (previous == TicketStatus.RESOLVED) {
                    ticket.setResolvedAt(null); // reabierto: el plazo de resolución vuelve a correr
                }
            }
            default -> { }
        }
        ticket.setStatus(target);
        record(ticket, actor, "status", previous.name(), target.name());
    }

    private void changeAssignee(Ticket ticket, AppUser actor, AppUser assignee) {
        AppUser previous = ticket.getAssignee();
        if (previous != null && Objects.equals(previous.getId(), assignee.getId())) {
            return;
        }
        ticket.setAssignee(assignee);
        record(ticket, actor, "assignee", previous == null ? null : previous.getName(), assignee.getName());
    }

    private Set<TicketStatus> allowedTransitions(Ticket ticket, AppUser me) {
        if (me.getRole() == Role.AGENT) {
            return ticket.getStatus().agentTransitions();
        }
        if (Objects.equals(ticket.getRequester().getId(), me.getId())) {
            return ticket.getStatus().requesterTransitions();
        }
        return EnumSet.noneOf(TicketStatus.class);
    }

    private void record(Ticket ticket, AppUser actor, String field, String oldValue, String newValue) {
        events.save(new TicketEvent(ticket, actor, field, oldValue, newValue, now()));
    }

    private Ticket find(Long id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket " + id + " no encontrado"));
    }

    /** Un usuario que pide un ticket ajeno recibe 404, para no revelar que existe. */
    private Ticket findVisible(Long id, AppUser me) {
        Ticket ticket = find(id);
        if (me.getRole() != Role.AGENT && !Objects.equals(ticket.getRequester().getId(), me.getId())) {
            throw new NotFoundException("Ticket " + id + " no encontrado");
        }
        return ticket;
    }

    private AppUser requireAgent() {
        AppUser me = currentUser.get();
        if (me.getRole() != Role.AGENT) {
            throw new ForbiddenException("Acción reservada a agentes");
        }
        return me;
    }

    private Instant now() {
        return Instant.now(clock);
    }

    private static Long parseId(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("Filtro de asignado inválido: " + value);
        }
    }

    // --- mapeo a DTOs ---

    TicketSummary toSummary(Ticket t) {
        return new TicketSummary(t.getId(), t.getTitle(), t.getCategory(), t.getPriority(), t.getStatus(),
                UserResponse.from(t.getRequester()), UserResponse.from(t.getAssignee()), t.getCreatedAt(),
                sla.firstResponse(t), sla.resolution(t));
    }

    private static CommentResponse toResponse(TicketComment c) {
        return new CommentResponse(c.getId(), UserResponse.from(c.getAuthor()), c.getBody(), c.isInternal(), c.getCreatedAt());
    }

    private static EventResponse toResponse(TicketEvent e) {
        return new EventResponse(e.getId(), UserResponse.from(e.getActor()), e.getField(), e.getOldValue(),
                e.getNewValue(), e.getCreatedAt());
    }
}
