package com.example.AI_mock_interviewer.service.ai.dto;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.QuestionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Một câu hỏi do AI sinh ra (chưa gắn vào session/DB).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedQuestion {
    private String questionText;
    private QuestionTypeEnum questionType;
    private DifficultyEnum difficulty;
}
