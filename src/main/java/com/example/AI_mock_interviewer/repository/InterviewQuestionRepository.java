package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.InterviewQuestions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InterviewQuestionRepository extends JpaRepository<InterviewQuestions, Long> {

    List<InterviewQuestions> findBySessionIdOrderByQuestionNumberAsc(Long sessionId);

    Optional<InterviewQuestions> findBySessionIdAndQuestionNumber(Long sessionId, Integer questionNumber);
}
