package com.example.AI_mock_interviewer.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AnswerEvaluationResponse {
    Long answerId;
    Long questionId;
    String answerText;
    BigDecimal score;
    String feedback;
    String strengths;
    String weaknesses;
    String modelAnswer;
    Instant evaluatedAt;
}
