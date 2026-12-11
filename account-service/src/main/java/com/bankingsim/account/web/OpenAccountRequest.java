package com.bankingsim.account.web;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record OpenAccountRequest(
        @NotBlank @Size(max = 120) String holderName,
        @NotBlank @Pattern(regexp = "\\d{11}", message = "must contain the 11 digits of the CPF") String holderDocument,
        @PositiveOrZero @Digits(integer = 15, fraction = 2) BigDecimal initialDeposit) {
}
