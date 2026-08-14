package com.example.AI_mock_interviewer.dto.response;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.QuestionTypeEnum;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QuestionResponse {
    Long id;
    Integer questionNumber;
    String questionText;
    QuestionTypeEnum questionType;
    DifficultyEnum difficulty;
    boolean answered;

    /** Kết quả chấm điểm (null nếu chưa trả lời). */
    AnswerEvaluationResponse evaluation;
}
