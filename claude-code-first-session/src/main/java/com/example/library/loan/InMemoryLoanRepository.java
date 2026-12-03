package com.example.library.loan;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryLoanRepository implements LoanRepository {

    private final Map<Long, Loan> loans = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public Optional<Loan> findById(long id) {
        return Optional.ofNullable(loans.get(id));
    }

    @Override
    public List<Loan> findActiveByMember(long memberId) {
        return loans.values().stream()
                .filter(loan -> loan.memberId() == memberId && loan.isActive())
                .toList();
    }

    @Override
    public Loan save(Loan loan) {
        loans.put(loan.id(), loan);
        return loan;
    }

    @Override
    public long nextId() {
        return ids.incrementAndGet();
    }
}
