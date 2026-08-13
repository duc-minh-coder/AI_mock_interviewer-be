package com.example.AI_mock_interviewer.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InterviewResultResponse {
    Long sessionId;
    String position;
    BigDecimal totalScore;
    Integer totalQuestions;
    Integer answeredQuestions;
    List<InterviewQuestionResponse> questions;
    String overallFeedback;
    List<String> strengths;
    List<String> weaknesses;
}
