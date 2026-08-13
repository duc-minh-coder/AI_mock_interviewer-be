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
public class SubmitAnswerResponse {
    BigDecimal score;
    String feedback;
    List<String> strengths;
    List<String> weaknesses;
    String modelAnswer;
    String nextQuestion;
}
