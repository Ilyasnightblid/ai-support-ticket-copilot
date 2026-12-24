package com.ilyas.copilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(min = 5, max = 200) String title,
        @NotBlank @Size(min = 10, max = 4000) String description) {
}
