package com.example.AI_mock_interviewer.dto.response;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewSessionStatusEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InterviewSessionResponse {
    Long id;
    String position;
    String jobTitle;
    DifficultyEnum difficulty;
    InterviewTypeEnum interviewType;
    Integer totalQuestions;
    Integer answeredQuestions;
    BigDecimal totalScore;
    InterviewSessionStatusEnum status;
    String overallFeedback;
    Instant startedAt;
    Instant completedAt;
    Instant createdAt;

    List<QuestionResponse> questions;
}
