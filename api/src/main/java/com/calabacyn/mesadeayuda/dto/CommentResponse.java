package com.calabacyn.mesadeayuda.dto;

import java.time.Instant;

public record CommentResponse(Long id, UserResponse author, String body, boolean internal, Instant createdAt) {
}
