package com.booklobby.backend.repository;

import com.booklobby.backend.model.OtpRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Repository
public interface OtpRepository extends JpaRepository<OtpRecord, Long> {

    // ← changed IsUsed to UsedFalse matches field name 'used'
    Optional<OtpRecord> findTopByEmailAndUsedFalseOrderByExpiresAtDesc(String email);

    @Modifying
    @Transactional
    @Query("DELETE FROM OtpRecord o WHERE o.email = :email")
    void deleteAllByEmail(String email);
}