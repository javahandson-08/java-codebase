package com.example.library.loan;

import java.util.List;
import java.util.Optional;

public interface LoanRepository {

    Optional<Loan> findById(long id);

    List<Loan> findActiveByMember(long memberId);

    Loan save(Loan loan);

    long nextId();
}
