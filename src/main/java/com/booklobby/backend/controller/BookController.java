package com.booklobby.backend.controller;
import com.booklobby.backend.model.Book;
import com.booklobby.backend.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/books")
public class BookController {

    @Autowired
    private BookRepository bookRepository;

    @GetMapping
    public ResponseEntity<List<Book>> getAllBooks() {
        try {
            List<Book> books = bookRepository.findAll();
            return ResponseEntity.ok(books);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Book> updateBook(@PathVariable Long id, @RequestBody Book bookDetails) {
        try {
            Book existingBook = bookRepository.findById(id).orElse(null);
            if (existingBook == null) {
                return ResponseEntity.notFound().build();
            }

            existingBook.setTitle(bookDetails.getTitle());
            existingBook.setAuthor(bookDetails.getAuthor());
            existingBook.setCategory(bookDetails.getCategory());

            existingBook.setTotalCopies(bookDetails.getTotalCopies());
            existingBook.setAvailableCopies(bookDetails.getAvailableCopies());

            existingBook.setIsbn(bookDetails.getIsbn());

            Book savedBook = bookRepository.save(existingBook);
            return ResponseEntity.ok(savedBook);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        try {
            if (!bookRepository.existsById(id)) {
                return ResponseEntity.notFound().build();
            }
            bookRepository.deleteById(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/daily-activity")
    public ResponseEntity<Map<String, Object>> getDailyActivity() {
        try {
            // In the future, you will query your database for records created TODAY.
            // For now, we structure the exact JSON response the frontend expects:
            Map<String, Object> response = new HashMap<>();

            // 1. The Summary Counts
            response.put("todayIssues", 12); // Example count
            response.put("todayReturns", 5); // Example count

            // 2. The Detailed Logs (List of Maps/DTOs)
            // Replace this with: reportService.getTodaysLogs();
            List<Map<String, Object>> logs = new ArrayList<>();
            response.put("logs", logs);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

}

