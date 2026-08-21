package com.booklobby.backend.repository;

import com.booklobby.backend.model.IssueRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
// 1. Add this import to accept variables in our queries!
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;

// 2. Add this import to handle the date format!
import java.time.LocalDate;
import java.util.List;

@Repository
public interface IssueRecordRepository extends JpaRepository<IssueRecord, Long> {

    // 3. Replaced CURRENT_DATE with :filterDate to count issues for ANY specific day
    @Query("SELECT COUNT(r) FROM IssueRecord r WHERE DATE(r.issuedAt) = :filterDate")
    long countIssuesByDate(@Param("filterDate") LocalDate filterDate);

    // 4. Replaced CURRENT_DATE with :filterDate to count returns for ANY specific day
    @Query("SELECT COUNT(r) FROM IssueRecord r WHERE DATE(r.returnedAt) = :filterDate")
    long countReturnsByDate(@Param("filterDate") LocalDate filterDate);

    // 5. Get all rows where the book was EITHER issued OR returned on the specific filterDate
    @Query("SELECT r FROM IssueRecord r WHERE DATE(r.issuedAt) = :filterDate OR DATE(r.returnedAt) = :filterDate")
    List<IssueRecord> findActivityByDate(@Param("filterDate") LocalDate filterDate);

    // ... (Keep your existing findAllHistoryDesc methods exactly the same below this line!)
    @Query("SELECT r FROM IssueRecord r ORDER BY r.issuedAt DESC")
    List<IssueRecord> findAllHistoryDesc();

    @Query("SELECT r FROM IssueRecord r ORDER BY r.issuedAt DESC")
    List<IssueRecord> findAllHistoryDesc(Pageable pageable);
}