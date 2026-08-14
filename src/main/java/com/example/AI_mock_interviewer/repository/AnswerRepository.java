package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.Answers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AnswerRepository extends JpaRepository<Answers, Long> {

    Optional<Answers> findByQuestionId(Long questionId);

    boolean existsByQuestionId(Long questionId);
}
