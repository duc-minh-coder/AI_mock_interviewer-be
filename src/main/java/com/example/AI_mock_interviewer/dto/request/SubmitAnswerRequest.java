package com.example.AI_mock_interviewer.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class SubmitAnswerRequest {
    Long sessionId;

    @NotNull(message = "INTERVIEW_QUESTION_NOT_FOUND")
    Long questionId;

    /** Câu trả lời của ứng viên (có thể rỗng nếu bỏ qua). */
    @Builder.Default
    String answerText = "";
}
