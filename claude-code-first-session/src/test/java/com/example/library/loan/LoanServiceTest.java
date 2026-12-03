package com.example.library.loan;

import com.example.library.book.Book;
import com.example.library.book.BookRepository;
import com.example.library.member.Member;
import com.example.library.member.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private MemberRepository memberRepository;

    private LoanService loanService;

    @BeforeEach
    void setUp() {
        // Clock is not a mock, so the service is built by hand instead of with @InjectMocks.
        loanService = new LoanService(loanRepository, bookRepository, memberRepository, CLOCK);
    }

    // ---- borrow ----

    @Test
    void borrow_createsLoanDueInFourteenDaysAndTakesOneCopy() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember()));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(2, 2)));
        when(loanRepository.findActiveByMember(1L)).thenReturn(List.of());
        when(loanRepository.nextId()).thenReturn(7L);
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Loan loan = loanService.borrow(1L, "978-1");

        assertEquals(7L, loan.id());
        assertEquals(1L, loan.memberId());
        assertEquals("978-1", loan.isbn());
        assertEquals(TODAY, loan.borrowedOn());
        assertEquals(TODAY.plusDays(14), loan.dueOn());
        assertNull(loan.returnedOn());

        ArgumentCaptor<Book> savedBook = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(savedBook.capture());
        assertEquals(1, savedBook.getValue().availableCopies());
    }

    @Test
    void borrow_allowsMemberWithTwoActiveLoans() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember()));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(1, 1)));
        when(loanRepository.findActiveByMember(1L)).thenReturn(List.of(activeLoan(10L), activeLoan(11L)));
        when(loanRepository.nextId()).thenReturn(12L);
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Loan loan = loanService.borrow(1L, "978-1");

        assertEquals(12L, loan.id());
    }

    @Test
    void borrow_rejectsUnknownMember() {
        when(memberRepository.findById(1L)).thenReturn(Optional.empty());

        LoanException ex = assertThrows(LoanException.class, () -> loanService.borrow(1L, "978-1"));

        assertEquals("No member with id 1", ex.getMessage());
        verifyNothingSaved();
    }

    @Test
    void borrow_rejectsInactiveMember() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember().deactivate()));

        LoanException ex = assertThrows(LoanException.class, () -> loanService.borrow(1L, "978-1"));

        assertEquals("Member 1 is not active", ex.getMessage());
        verifyNothingSaved();
    }

    @Test
    void borrow_rejectsUnknownBook() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember()));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.empty());

        LoanException ex = assertThrows(LoanException.class, () -> loanService.borrow(1L, "978-1"));

        assertEquals("No book with ISBN 978-1", ex.getMessage());
        verifyNothingSaved();
    }

    @Test
    void borrow_rejectsBookWithNoAvailableCopies() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember()));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(1, 0)));

        LoanException ex = assertThrows(LoanException.class, () -> loanService.borrow(1L, "978-1"));

        assertEquals("No copies of 978-1 are available", ex.getMessage());
        verifyNothingSaved();
    }

    @Test
    void borrow_rejectsMemberAtLoanLimit() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember()));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(1, 1)));
        when(loanRepository.findActiveByMember(1L))
                .thenReturn(List.of(activeLoan(10L), activeLoan(11L), activeLoan(12L)));

        LoanException ex = assertThrows(LoanException.class, () -> loanService.borrow(1L, "978-1"));

        assertEquals("Member 1 already has 3 books", ex.getMessage());
        verifyNothingSaved();
    }

    // ---- returnBook ----

    @Test
    void returnBook_onDueDate_chargesNothingAndRestoresCopy() {
        Loan loan = loanDueOn(TODAY);
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(2, 1)));

        BigDecimal fee = loanService.returnBook(5L);

        assertEquals(0, fee.compareTo(BigDecimal.ZERO));
        verify(loanRepository).save(loan.markReturned(TODAY));
        ArgumentCaptor<Book> savedBook = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(savedBook.capture());
        assertEquals(2, savedBook.getValue().availableCopies());
    }

    @Test
    void returnBook_early_chargesNothing() {
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loanDueOn(TODAY.plusDays(3))));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(2, 1)));

        BigDecimal fee = loanService.returnBook(5L);

        assertEquals(0, fee.compareTo(BigDecimal.ZERO));
    }

    @Test
    void returnBook_oneDayLate_chargesFiftyCents() {
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loanDueOn(TODAY.minusDays(1))));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(2, 1)));

        BigDecimal fee = loanService.returnBook(5L);

        assertEquals(0, fee.compareTo(new BigDecimal("0.50")));
    }

    @Test
    void returnBook_twentyDaysLate_chargesExactlyTheCap() {
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loanDueOn(TODAY.minusDays(20))));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(2, 1)));

        BigDecimal fee = loanService.returnBook(5L);

        assertEquals(0, fee.compareTo(new BigDecimal("10.00")));
    }

    @Test
    void returnBook_veryLate_capsFeeAtTen() {
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loanDueOn(TODAY.minusDays(45))));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.of(book(2, 1)));

        BigDecimal fee = loanService.returnBook(5L);

        assertEquals(0, fee.compareTo(new BigDecimal("10.00")));
    }

    @Test
    void returnBook_stillMarksLoanReturnedWhenBookNoLongerExists() {
        Loan loan = loanDueOn(TODAY);
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.empty());

        BigDecimal fee = loanService.returnBook(5L);

        assertEquals(0, fee.compareTo(BigDecimal.ZERO));
        verify(loanRepository).save(loan.markReturned(TODAY));
        verify(bookRepository, never()).save(any());
    }

    @Test
    void returnBook_rejectsUnknownLoan() {
        when(loanRepository.findById(5L)).thenReturn(Optional.empty());

        LoanException ex = assertThrows(LoanException.class, () -> loanService.returnBook(5L));

        assertEquals("No loan with id 5", ex.getMessage());
        verifyNothingSaved();
    }

    @Test
    void returnBook_rejectsLoanAlreadyReturned() {
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loanDueOn(TODAY).markReturned(TODAY.minusDays(1))));

        LoanException ex = assertThrows(LoanException.class, () -> loanService.returnBook(5L));

        assertEquals("Loan 5 was already returned", ex.getMessage());
        verifyNothingSaved();
    }

    // ---- helpers ----

    private void verifyNothingSaved() {
        verify(loanRepository, never()).save(any());
        verify(bookRepository, never()).save(any());
    }

    private static Member activeMember() {
        return new Member(1L, "Ada Lovelace", "ada@example.com", true);
    }

    private static Book book(int total, int available) {
        return new Book("978-1", "Effective Java", "Joshua Bloch", total, available);
    }

    private static Loan activeLoan(long id) {
        return new Loan(id, 1L, "978-" + id, TODAY.minusDays(1), TODAY.plusDays(13), null);
    }

    private static Loan loanDueOn(LocalDate dueOn) {
        return new Loan(5L, 1L, "978-1", dueOn.minusDays(14), dueOn, null);
    }
}
