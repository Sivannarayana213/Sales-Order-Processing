package com.stapta.salesorder.dto;

import jakarta.validation.constraints.NotBlank;

public record ProcessOrderRequest(
        @NotBlank String rawText
) {
}
