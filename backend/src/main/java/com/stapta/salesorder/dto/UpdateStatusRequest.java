package com.stapta.salesorder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateStatusRequest(
        @NotBlank
        @Pattern(
                regexp = "APPROVED|REJECTED|NEEDS_REVIEW",
                message = "Status must be APPROVED, REJECTED, or NEEDS_REVIEW"
        )
        String status
) {}