package com.booklobby.backend.service;

import com.booklobby.backend.model.IssueRecord;
import com.booklobby.backend.repository.IssueRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    @Autowired
    private IssueRecordRepository issueRepository;

    public long countTodayIssues() {
        return issueRepository.countTodayIssues();
    }

    public long countTodayReturns() {
        return issueRepository.countTodayReturns();
    }

    public List<Map<String, Object>> getTodayLogs() {
        List<IssueRecord> todayRecords = issueRepository.findTodaysActivity();
        List<Map<String, Object>> logs = new ArrayList<>();

        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy");

        LocalDate today = LocalDate.now();

        for (IssueRecord tx : todayRecords) {

            String email = (tx.getUser() != null) ? tx.getUser().getEmail() : "N/A";
            String contact = (tx.getUser() != null) ? tx.getUser().getMobile() : "N/A";

            String memberName = (tx.getUser() != null) ? tx.getUser().getUsername() : "Unknown";
            String bookTitle = (tx.getBook() != null) ? tx.getBook().getTitle() : "Unknown";

            if (tx.getIssuedAt() != null && tx.getIssuedAt().toLocalDate().equals(today)) {
                Map<String, Object> issueLog = new HashMap<>();
                issueLog.put("action", "ISSUED");
                issueLog.put("book_title", bookTitle);
                issueLog.put("member_name", memberName);
                issueLog.put("time", tx.getIssuedAt().format(timeFormatter));

                issueLog.put("email", email);
                issueLog.put("contact", contact);
                issueLog.put("issued_date", tx.getIssuedAt().format(dateFormatter));
                issueLog.put("returned_date", tx.getReturnedAt() != null ? tx.getReturnedAt().format(dateFormatter) : "Pending");
                issueLog.put("fine", tx.getFineAmount() != null ? tx.getFineAmount() : 0);

                logs.add(issueLog);
            }

            if (tx.getReturnedAt() != null && tx.getReturnedAt().toLocalDate().equals(today)) {
                Map<String, Object> returnLog = new HashMap<>();
                returnLog.put("action", "RETURNED");
                returnLog.put("book_title", bookTitle);
                returnLog.put("member_name", memberName);
                returnLog.put("time", tx.getReturnedAt().format(timeFormatter));

                returnLog.put("email", email);
                returnLog.put("contact", contact);
                returnLog.put("issued_date", tx.getIssuedAt() != null ? tx.getIssuedAt().format(dateFormatter) : "N/A");
                returnLog.put("returned_date", tx.getReturnedAt().format(dateFormatter));
                returnLog.put("fine", tx.getFineAmount() != null ? tx.getFineAmount() : 0);

                if (tx.getFineAmount() != null && tx.getFineAmount() > 0) {
                    returnLog.put("fine", tx.getFineAmount());
                }
                logs.add(returnLog);
            }
        }

        return logs;
    }


    public List<Map<String, Object>> getGlobalBorrowHistory(int page, int size) {

        Pageable pageable = PageRequest.of(page, size);

        List<IssueRecord> allRecords = issueRepository.findAllHistoryDesc(pageable);

        List<Map<String, Object>> history = new ArrayList<>();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
        LocalDate today = LocalDate.now();

        for (IssueRecord tx : allRecords) {
            Map<String, Object> recordMap = new HashMap<>();

            recordMap.put("title", tx.getBook() != null ? tx.getBook().getTitle() : "Unknown Book");
            recordMap.put("member_name", tx.getUser() != null ? tx.getUser().getUsername() : "Unknown User");

            recordMap.put("issued_at", tx.getIssuedAt() != null ? tx.getIssuedAt().format(dateFormatter) : "N/A");
            recordMap.put("due_date", tx.getDueDate() != null ? tx.getDueDate().format(dateFormatter) : "N/A");

            // Logic to determine Status
            if (tx.getReturnedAt() != null) {
                recordMap.put("status", "RETURNED");
                recordMap.put("returned_at", tx.getReturnedAt().format(dateFormatter));
            } else if (tx.getDueDate() != null && tx.getDueDate().toLocalDate().isBefore(today)) {
                recordMap.put("status", "OVERDUE");
            } else {
                recordMap.put("status", "ACTIVE");
            }

            if (tx.getFineAmount() != null && tx.getFineAmount() > 0) {
                recordMap.put("fine_amount", tx.getFineAmount());
            }

            history.add(recordMap);
        }
        return history;
    }
}