package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.OTPs;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.enums.OTPTypeEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OTPRepository extends JpaRepository<OTPs, UUID> {
    Optional<OTPs> findByTarget(String target);
    Optional<OTPs> findTopByTargetAndIsUsedFalseAndExpiryTimeAfterOrderByCreatedAtDesc(
            String target, Instant now
    );
    // Lấy mã OTP chưa dùng mới nhất theo target + type
    Optional<OTPs> findTopByTargetAndTypeAndIsUsedFalseOrderByCreatedAtDesc(String target, OTPTypeEnum type);

    List<OTPs> findAllByTargetAndType(String target, OTPTypeEnum type);

    @Modifying
    @Query("DELETE FROM OTPs o " +
            "WHERE o.target = :target " +
            "AND o.type = :type")
    void deleteByTargetAndType(String target, OTPTypeEnum type);

    // Hoặc theo user + type
    Optional<OTPs> findTopByUserAndTypeAndIsUsedFalseOrderByCreatedAtDesc(Users user, OTPTypeEnum type);

}
