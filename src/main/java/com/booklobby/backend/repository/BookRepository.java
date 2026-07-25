package com.booklobby.backend.repository;

import org.springframework.data.jpa.repository.Query;
import com.booklobby.backend.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findByCategoryIgnoreCase(String category);
    List<Book> findByTitleContainingIgnoreCase(String title);
    boolean existsByIsbn(String isbn);
    @Query("SELECT SUM(b.totalCopies - b.availableCopies) FROM Book b")
    Long countCurrentlyIssuedBooks();
}
