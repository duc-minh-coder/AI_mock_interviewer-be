package com.example.AI_mock_interviewer.dto.response;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewSessionStatusEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InterviewSessionResponse {
    Long id;
    String position;
    DifficultyEnum difficulty;
    InterviewTypeEnum interviewType;
    Integer totalQuestions;
    Integer answeredQuestions;
    BigDecimal totalScore;
    InterviewSessionStatusEnum status;
    Instant startedAt;
    Instant completedAt;
    Instant createdAt;
}
