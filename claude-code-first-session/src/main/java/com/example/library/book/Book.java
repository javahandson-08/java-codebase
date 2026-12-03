package com.example.library.book;

public record Book(String isbn, String title, String author, int totalCopies, int availableCopies) {

    public Book {
        if (totalCopies < 0 || availableCopies < 0 || availableCopies > totalCopies) {
            throw new IllegalArgumentException("Invalid copy counts for " + isbn);
        }
    }

    public Book withAvailableCopies(int newAvailable) {
        return new Book(isbn, title, author, totalCopies, newAvailable);
    }
}
