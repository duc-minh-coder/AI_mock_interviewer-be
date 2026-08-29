package com.example.AI_mock_interviewer.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AdminInterviewSessionResponse {
    Long sessionId;
    UUID userId;
    String userName;
    String userEmail;
    String position;
    String jobTitle;
    String status;
    Integer totalQuestions;
    Integer answeredQuestions;
    BigDecimal totalScore;
    Instant createdAt;
    Instant completedAt;
    List<AdminQuestionAnswerResponse> questions;
}
