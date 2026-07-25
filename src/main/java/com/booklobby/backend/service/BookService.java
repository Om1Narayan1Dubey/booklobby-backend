package com.booklobby.backend.service;

import com.booklobby.backend.dto.AddBookRequest;
import com.booklobby.backend.model.Book;
import com.booklobby.backend.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BookService {

    @Autowired
    private BookRepository bookRepository;

    public void addNewBook(AddBookRequest request) {
        Book newBook = new Book();
        newBook.setTitle(request.getTitle());
        newBook.setAuthor(request.getAuthor());
        newBook.setCategory(request.getCategory());

        // When a book is added, all copies are available!
        newBook.setTotalCopies(request.getTotalCopies());
        newBook.setAvailableCopies(request.getTotalCopies());

        bookRepository.save(newBook); // Saves to the MySQL database
    }
}
