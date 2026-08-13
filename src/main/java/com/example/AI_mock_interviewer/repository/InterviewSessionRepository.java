package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.InterviewSessions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InterviewSessionRepository extends JpaRepository<InterviewSessions, Long> {
    List<InterviewSessions> findByUserId(UUID userId);
}
