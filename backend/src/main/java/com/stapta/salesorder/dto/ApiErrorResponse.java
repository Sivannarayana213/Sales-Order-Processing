package com.stapta.salesorder.dto;

public record ApiErrorResponse(
        String code,
        String message
) {
}
