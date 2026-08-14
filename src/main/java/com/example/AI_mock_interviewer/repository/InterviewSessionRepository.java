package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.InterviewSessions;
import com.example.AI_mock_interviewer.enums.InterviewSessionStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InterviewSessionRepository extends JpaRepository<InterviewSessions, Long> {

    List<InterviewSessions> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<InterviewSessions> findByIdAndUserId(Long id, UUID userId);

    List<InterviewSessions> findByUserIdAndStatusOrderByCompletedAtDesc(
            UUID userId, InterviewSessionStatusEnum status);

    long countByUserIdAndStatus(UUID userId, InterviewSessionStatusEnum status);
}
