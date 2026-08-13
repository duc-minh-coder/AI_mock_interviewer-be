package com.example.AI_mock_interviewer.dto.response;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.QuestionTypeEnum;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InterviewQuestionResponse {
    Long id;
    Integer questionNumber;
    String questionText;
    QuestionTypeEnum questionType;
    DifficultyEnum difficulty;
    Boolean isFollowUp;
    Instant createdAt;
}
