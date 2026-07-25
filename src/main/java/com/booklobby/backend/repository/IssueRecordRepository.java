package com.booklobby.backend.repository;

import com.booklobby.backend.model.IssueRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Repository
public interface IssueRecordRepository extends JpaRepository<IssueRecord, Long> {

    // 1. Count rows where issued_at is TODAY
    @Query("SELECT COUNT(r) FROM IssueRecord r WHERE DATE(r.issuedAt) = CURRENT_DATE")
    long countTodayIssues();

    // 2. Count rows where returned_at is TODAY
    @Query("SELECT COUNT(r) FROM IssueRecord r WHERE DATE(r.returnedAt) = CURRENT_DATE")
    long countTodayReturns();

    // 3. Get all rows where the book was EITHER issued today OR returned today
    @Query("SELECT r FROM IssueRecord r WHERE DATE(r.issuedAt) = CURRENT_DATE OR DATE(r.returnedAt) = CURRENT_DATE")
    List<IssueRecord> findTodaysActivity();

    @Query("SELECT r FROM IssueRecord r ORDER BY r.issuedAt DESC")
    List<IssueRecord> findAllHistoryDesc();

    @Query("SELECT r FROM IssueRecord r ORDER BY r.issuedAt DESC")
    List<IssueRecord> findAllHistoryDesc(Pageable pageable);
}