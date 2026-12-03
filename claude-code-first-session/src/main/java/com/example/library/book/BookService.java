package com.example.library.book;

import java.util.Comparator;
import java.util.List;

public class BookService {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public Book addBook(String isbn, String title, String author, int copies) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN is required");
        }
        if (copies < 1) {
            throw new IllegalArgumentException("At least one copy is required");
        }
        if (bookRepository.findByIsbn(isbn).isPresent()) {
            throw new IllegalStateException("Book already exists: " + isbn);
        }
        return bookRepository.save(new Book(isbn, title, author, copies, copies));
    }

    public List<Book> findAvailable() {
        return bookRepository.findAll().stream()
                .filter(book -> book.availableCopies() > 0)
                .sorted(Comparator.comparing(Book::title))
                .toList();
    }
}
