package com.example.library.book;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void addBook_savesBookWithAllCopiesAvailable() {
        when(bookRepository.findByIsbn("978-1")).thenReturn(Optional.empty());
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book saved = bookService.addBook("978-1", "Effective Java", "Joshua Bloch", 2);

        assertEquals(2, saved.totalCopies());
        assertEquals(2, saved.availableCopies());
    }

    @Test
    void addBook_rejectsDuplicateIsbn() {
        when(bookRepository.findByIsbn("978-1"))
                .thenReturn(Optional.of(new Book("978-1", "Effective Java", "Joshua Bloch", 1, 1)));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> bookService.addBook("978-1", "Effective Java", "Joshua Bloch", 1));

        assertEquals("Book already exists: 978-1", ex.getMessage());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void findAvailable_skipsBooksWithNoCopiesAndSortsByTitle() {
        when(bookRepository.findAll()).thenReturn(List.of(
                new Book("3", "Spring in Action", "Craig Walls", 1, 1),
                new Book("2", "Java Concurrency in Practice", "Brian Goetz", 1, 0),
                new Book("1", "Effective Java", "Joshua Bloch", 2, 1)));

        List<Book> available = bookService.findAvailable();

        assertEquals(List.of("Effective Java", "Spring in Action"), available.stream().map(Book::title).toList());
    }
}
