package com.booklobby.backend.controller;

import com.booklobby.backend.dto.AddBookRequest;
import com.booklobby.backend.dto.DashboardStatsResponse;
import com.booklobby.backend.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import com.booklobby.backend.exception.UserAlreadyExistsException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    private BookService bookService;


    @GetMapping("/dashboard")
    public ResponseEntity<DashboardStatsResponse> getDashboardStats() {
        Long totalUsers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        Long totalBooks = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM books", Long.class);
        Long currentlyIssued = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM issue_records WHERE returned_at IS NULL", Long.class);
        Long overdueCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM issue_records WHERE returned_at IS NULL AND due_date < NOW()", Long.class);

        return ResponseEntity.ok(DashboardStatsResponse.builder()
                .totalUsers(totalUsers != null ? totalUsers : 0)
                .totalBooks(totalBooks != null ? totalBooks : 0)
                .currentlyIssued(currentlyIssued != null ? currentlyIssued : 0)
                .overdueCount(overdueCount != null ? overdueCount : 0)
                .usersChart(getHistoricalData("users", "created_at"))
                .booksChart(getHistoricalData("books", "added_at"))
                .issuedChart(getHistoricalData("issue_records", "issued_at"))
                .overdueChart(getOverdueHistoricalData())
                .build());
    }

    private List<Double> getHistoricalData(String tableName, String dateColumn) {
        List<Double> data = new ArrayList<>(Collections.nCopies(60, 0.0));
        try {
            if (dateColumn.equals("id")) {
                Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableName, Long.class);
                data.set(59, total != null ? total.doubleValue() : 0.0);
                return data;
            }

            String sql = "SELECT DATEDIFF(NOW(), " + dateColumn + ") as days_ago, COUNT(*) as cnt " +
                    "FROM " + tableName + " " +
                    "WHERE " + dateColumn + " >= DATE_SUB(NOW(), INTERVAL 59 DAY) " +
                    "GROUP BY days_ago";

            jdbcTemplate.query(sql, rs -> {
                int daysAgo = rs.getInt("days_ago");
                double count = rs.getDouble("cnt");
                if (daysAgo >= 0 && daysAgo < 60) {
                    data.set(59 - daysAgo, count);
                }
            });
        } catch (Exception e) {
            System.out.println("Could not fetch historical data for " + tableName);
        }
        return data;
    }

    private List<Double> getOverdueHistoricalData() {
        List<Double> data = new ArrayList<>(Collections.nCopies(60, 0.0));
        try {
            String sql = "SELECT DATEDIFF(NOW(), due_date) as days_ago, COUNT(*) as cnt " +
                    "FROM issue_records " +
                    "WHERE returned_at IS NULL AND due_date < NOW() AND due_date >= DATE_SUB(NOW(), INTERVAL 59 DAY) " +
                    "GROUP BY days_ago";

            jdbcTemplate.query(sql, rs -> {
                int daysAgo = rs.getInt("days_ago");
                double count = rs.getDouble("cnt");
                if (daysAgo >= 0 && daysAgo < 60) {
                    data.set(59 - daysAgo, count);
                }
            });
        } catch (Exception e) {
            System.out.println("Could not fetch overdue historical data");
        }
        return data;
    }


    @GetMapping("/members")
    public ResponseEntity<List<Map<String, Object>>> getAllMembers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {

        int offset = page * size;
        List<Map<String, Object>> members;

        // If the user typed something, run the search query
        if (search != null && !search.trim().isEmpty()) {
            String searchParam = "%" + search.trim() + "%";
            String sql = "SELECT id, username as name, email, role, " +
                    "DATE_FORMAT(created_at, '%d/%m/%Y') as joined " +
                    "FROM users " +
                    "WHERE username LIKE ? OR email LIKE ? " +
                    "ORDER BY created_at DESC LIMIT ? OFFSET ?";

            members = jdbcTemplate.queryForList(sql, searchParam, searchParam, size, offset);
        } else {
            String sql = "SELECT id, username as name, email, role, " +
                    "DATE_FORMAT(created_at, '%d/%m/%Y') as joined " +
                    "FROM users ORDER BY created_at DESC LIMIT ? OFFSET ?";

            members = jdbcTemplate.queryForList(sql, size, offset);
        }

        return ResponseEntity.ok(members);
    }

    @GetMapping("/members/{id}/history")
    public ResponseEntity<List<Map<String, Object>>> getMemberHistory(@PathVariable Long id) {
        String sql = "SELECT ir.id, b.title, b.author, " +
                "DATE_FORMAT(ir.issued_at, '%d/%m/%Y') as issued_at, " +
                "DATE_FORMAT(ir.due_date, '%d/%m/%Y') as due_date, " +
                "DATE_FORMAT(ir.returned_at, '%d/%m/%Y') as returned_at, " +
                "ir.fine_amount, " +
                "CASE " +
                "  WHEN ir.returned_at IS NOT NULL THEN 'RETURNED' " +
                "  WHEN ir.due_date < NOW() THEN 'OVERDUE' " +
                "  ELSE 'ACTIVE' " +
                "END as status " +
                "FROM issue_records ir " +
                "JOIN books b ON ir.book_id = b.id " +
                "WHERE ir.user_id = ? " +
                "ORDER BY ir.issued_at DESC";

        List<Map<String, Object>> history = jdbcTemplate.queryForList(sql, id);
        return ResponseEntity.ok(history);
    }

    @PostMapping("/members")
    public ResponseEntity<Map<String, String>> addMember(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String username = payload.get("username");

        Integer emailCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email);
        if (emailCount != null && emailCount > 0) {
            throw new UserAlreadyExistsException("This email is already registered.");
        }

        Integer usernameCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        if (usernameCount != null && usernameCount > 0) {
            throw new UserAlreadyExistsException("This username is already taken.");
        }

        String rawPassword = payload.get("password");
        String hashedPassword = org.springframework.security.crypto.bcrypt.BCrypt.hashpw(rawPassword, org.springframework.security.crypto.bcrypt.BCrypt.gensalt());

        String sql = "INSERT INTO users (username, email, password, role, is_verified, created_at) VALUES (?, ?, ?, ?, 0, NOW())";
        jdbcTemplate.update(sql, username, email, hashedPassword, payload.get("role"));

        return ResponseEntity.ok(Map.of("message", "User created successfully"));
    }

    @DeleteMapping("/members/{id}")
    public ResponseEntity<Map<String, String>> deleteMember(@PathVariable Long id) {
        jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    @PutMapping("/members/{id}/role")
    public ResponseEntity<Map<String, String>> updateUserRole(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        String newRole = payload.get("role");
        jdbcTemplate.update("UPDATE users SET role = ? WHERE id = ?", newRole, id);
        return ResponseEntity.ok(Map.of("message", "Role updated successfully"));
    }

    @GetMapping("/books")
    public ResponseEntity<List<Map<String, Object>>> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {

        int offset = page * size;
        List<Map<String, Object>> books;

        if (search != null && !search.trim().isEmpty()) {
            String searchParam = "%" + search.trim() + "%";
            String sql = "SELECT id, title, author, isbn, category, total_copies, available_copies, " +
                    "DATE_FORMAT(added_at, '%d/%m/%Y') as added_date " +
                    "FROM books " +
                    "WHERE title LIKE ? OR author LIKE ? OR isbn LIKE ? " +
                    "ORDER BY added_at DESC LIMIT ? OFFSET ?";

            books = jdbcTemplate.queryForList(sql, searchParam, searchParam, searchParam, size, offset);
        } else {
            String sql = "SELECT id, title, author, isbn, category, total_copies, available_copies, " +
                    "DATE_FORMAT(added_at, '%d/%m/%Y') as added_date " +
                    "FROM books ORDER BY added_at DESC LIMIT ? OFFSET ?";

            books = jdbcTemplate.queryForList(sql, size, offset);
        }

        return ResponseEntity.ok(books);
    }

    @PostMapping("/books/add")
    public ResponseEntity<?> addBook(@RequestBody AddBookRequest request) {
        try {
            bookService.addNewBook(request);
            return ResponseEntity.ok(Map.of("success", true, "message", "Book successfully added to the library!"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "Failed to add book."));
        }
    }

    @PostMapping("/books/issue")
    public ResponseEntity<Map<String, Object>> issueBook(@RequestBody Map<String, Object> payload) {
        try {
            Long userId = Long.valueOf(payload.get("userId").toString());
            Long bookId = Long.valueOf(payload.get("bookId").toString());

            // 1. Check if the book has available copies
            Integer available = jdbcTemplate.queryForObject(
                    "SELECT available_copies FROM books WHERE id = ?", Integer.class, bookId);

            if (available == null || available <= 0) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Book is out of stock!"));
            }

            // 2. Issue the book (Default due date: 14 days from now)
            String issueSql = "INSERT INTO issue_records (user_id, book_id, issued_at, due_date, fine_amount) " +
                    "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL 14 DAY), 0)";
            jdbcTemplate.update(issueSql, userId, bookId);

            // 3. Decrease available copies
            jdbcTemplate.update("UPDATE books SET available_copies = available_copies - 1 WHERE id = ?", bookId);

            return ResponseEntity.ok(Map.of("success", true, "message", "Book issued successfully!"));

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "Failed to issue book."));
        }
    }

    @PostMapping("/books/return")
    public ResponseEntity<Map<String, Object>> returnBook(@RequestBody Map<String, Object> payload) {
        try {
            Long issueId = Long.valueOf(payload.get("issueId").toString());

            // 1. Find which book is tied to this specific issue record
            Long bookId = jdbcTemplate.queryForObject(
                    "SELECT book_id FROM issue_records WHERE id = ?", Long.class, issueId);

            if (bookId != null) {
                // 2. Mark as returned
                jdbcTemplate.update("UPDATE issue_records SET returned_at = NOW() WHERE id = ?", issueId);

                // 3. Restock the book (Increase available copies)
                jdbcTemplate.update("UPDATE books SET available_copies = available_copies + 1 WHERE id = ?", bookId);

                return ResponseEntity.ok(Map.of("success", true, "message", "Book returned to inventory!"));
            }

            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Record not found."));

        } catch(Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "Failed to return book."));
        }
    }
}