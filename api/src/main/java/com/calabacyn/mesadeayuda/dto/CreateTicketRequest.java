package com.calabacyn.mesadeayuda.dto;

import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 4000) String description,
        @NotNull Category category,
        @NotNull Priority priority) {
}
