package com.library.loan;

public record LoanEvent(
        String type,
        Long loanId,
        Long bookId,
        String bookTitle,
        String borrowerName,
        String occurredAt) {
}
