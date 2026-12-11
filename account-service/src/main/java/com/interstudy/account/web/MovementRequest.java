package com.interstudy.account.web;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Pedido de débito ou crédito.
 * O {@code referenceId} identifica a operação de origem e torna a chamada idempotente.
 */
public record MovementRequest(
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 140) String description,
        @NotBlank @Size(max = 64) String referenceId) {
}
