package com.bankingsim.account.web;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Debit or credit request.
 * The {@code referenceId} identifies the originating operation and makes the call idempotent.
 */
public record MovementRequest(
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 140) String description,
        @NotBlank @Size(max = 64) String referenceId) {
}
