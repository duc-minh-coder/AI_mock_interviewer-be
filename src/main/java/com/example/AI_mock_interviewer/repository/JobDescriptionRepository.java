package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.JobDescriptions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobDescriptionRepository extends JpaRepository<JobDescriptions, Long> {

    List<JobDescriptions> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<JobDescriptions> findByIdAndUserId(Long id, UUID userId);
}
