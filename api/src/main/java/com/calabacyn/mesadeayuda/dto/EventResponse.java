package com.calabacyn.mesadeayuda.dto;

import java.time.Instant;

public record EventResponse(Long id, UserResponse actor, String field, String oldValue, String newValue, Instant createdAt) {
}
