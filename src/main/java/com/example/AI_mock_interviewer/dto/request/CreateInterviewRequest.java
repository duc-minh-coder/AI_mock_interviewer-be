package com.example.AI_mock_interviewer.dto.request;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateInterviewRequest {
    Long resumeId;
    Long jobDescriptionId;
    String position;
    DifficultyEnum difficulty;
    InterviewTypeEnum interviewType;
    Integer totalQuestions;
}
