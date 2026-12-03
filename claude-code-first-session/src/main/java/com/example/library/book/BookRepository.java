package com.example.library.book;

import java.util.List;
import java.util.Optional;

public interface BookRepository {

    Optional<Book> findByIsbn(String isbn);

    List<Book> findAll();

    Book save(Book book);
}
