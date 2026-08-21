package com.booklobby.backend.controller;

import com.booklobby.backend.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);

    @Autowired
    private ReportService reportService;


    @GetMapping("/daily-activity")
    public ResponseEntity<Map<String, Object>> getDailyActivity(
            @RequestParam(required = false) String date) {
        try {
            LocalDate filterDate = (date != null && !date.isEmpty())
                    ? LocalDate.parse(date)
                    : LocalDate.now();

            Map<String, Object> response = new HashMap<>();

            long todayIssues = reportService.countIssuesByDate(filterDate);
            long todayReturns = reportService.countReturnsByDate(filterDate);
            List<Map<String, Object>> logs = reportService.getActivityLogsByDate(filterDate);

            response.put("todayIssues", todayIssues);
            response.put("todayReturns", todayReturns);
            response.put("logs", logs);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to fetch daily activity dashboard data", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/borrow-history")
    public ResponseEntity<List<Map<String, Object>>> getBorrowHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<Map<String, Object>> history = reportService.getGlobalBorrowHistory(page, size);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            logger.error("Failed to fetch global borrow history", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}