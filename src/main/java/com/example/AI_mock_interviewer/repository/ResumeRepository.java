package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.Resumes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResumeRepository extends JpaRepository<Resumes, Long> {

    List<Resumes> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Resumes> findByIdAndUserId(Long id, UUID userId);
}
