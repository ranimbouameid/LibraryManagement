package com.library.loan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LoanRequest(
        @NotNull(message = "bookId est obligatoire") Long bookId,
        @NotBlank(message = "borrowerName est obligatoire") String borrowerName) {
}
