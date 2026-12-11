package com.calabacyn.mesadeayuda.dto;

/** Si assigneeId es null, el ticket se asigna a quien hace el pedido. */
public record AssignRequest(Long assigneeId) {
}
