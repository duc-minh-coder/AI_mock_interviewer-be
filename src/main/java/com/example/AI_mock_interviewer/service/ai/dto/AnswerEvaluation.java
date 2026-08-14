package com.example.AI_mock_interviewer.service.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Kết quả AI chấm điểm cho một câu trả lời.
 * score: thang điểm 0-10.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerEvaluation {
    private BigDecimal score;
    private String feedback;
    private String strengths;
    private String weaknesses;
    private String modelAnswer;
}
