package com.example.library.loan;

import com.example.library.book.Book;
import com.example.library.book.BookRepository;
import com.example.library.member.Member;
import com.example.library.member.MemberRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class LoanService {

    static final int LOAN_DAYS = 14;
    static final int MAX_ACTIVE_LOANS = 3;
    static final BigDecimal FEE_PER_DAY = new BigDecimal("0.50");
    static final BigDecimal MAX_FEE = new BigDecimal("10.00");

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    public LoanService(LoanRepository loanRepository, BookRepository bookRepository,
                       MemberRepository memberRepository, Clock clock) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.clock = clock;
    }

    public Loan borrow(long memberId, String isbn) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new LoanException("No member with id " + memberId));
        if (!member.active()) {
            throw new LoanException("Member " + memberId + " is not active");
        }
        Book book = bookRepository.findByIsbn(isbn)
                .orElseThrow(() -> new LoanException("No book with ISBN " + isbn));
        if (book.availableCopies() == 0) {
            throw new LoanException("No copies of " + isbn + " are available");
        }
        if (loanRepository.findActiveByMember(memberId).size() >= MAX_ACTIVE_LOANS) {
            throw new LoanException("Member " + memberId + " already has " + MAX_ACTIVE_LOANS + " books");
        }

        LocalDate today = LocalDate.now(clock);
        bookRepository.save(book.withAvailableCopies(book.availableCopies() - 1));
        return loanRepository.save(new Loan(loanRepository.nextId(), memberId, isbn, today, today.plusDays(LOAN_DAYS), null));
    }

    /** Returns the book and the late fee owed: 0.50 per day late, capped at 10.00. */
    public BigDecimal returnBook(long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanException("No loan with id " + loanId));
        if (!loan.isActive()) {
            throw new LoanException("Loan " + loanId + " was already returned");
        }

        LocalDate today = LocalDate.now(clock);
        loanRepository.save(loan.markReturned(today));
        bookRepository.findByIsbn(loan.isbn())
                .ifPresent(book -> bookRepository.save(book.withAvailableCopies(book.availableCopies() + 1)));

        long daysLate = ChronoUnit.DAYS.between(loan.dueOn(), today);
        if (daysLate <= 0) {
            return BigDecimal.ZERO;
        }
        return FEE_PER_DAY.multiply(BigDecimal.valueOf(daysLate)).min(MAX_FEE);
    }
}
