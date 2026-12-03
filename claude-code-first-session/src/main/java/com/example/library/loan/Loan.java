package com.example.library.loan;

import java.time.LocalDate;

public record Loan(long id, long memberId, String isbn, LocalDate borrowedOn, LocalDate dueOn, LocalDate returnedOn) {

    public boolean isActive() {
        return returnedOn == null;
    }

    public Loan markReturned(LocalDate date) {
        return new Loan(id, memberId, isbn, borrowedOn, dueOn, date);
    }
}
