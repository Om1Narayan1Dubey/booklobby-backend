package com.booklobby.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class DashboardStatsResponse {
    private long totalUsers;
    private long totalBooks;
    private long currentlyIssued;
    private long overdueCount;

    // Arrays representing 60 days of data for the graph
    private List<Double> usersChart;
    private List<Double> booksChart;
    private List<Double> issuedChart;
    private List<Double> overdueChart;
}
