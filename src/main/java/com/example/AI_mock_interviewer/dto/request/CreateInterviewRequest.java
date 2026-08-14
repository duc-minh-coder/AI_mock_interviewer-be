package com.example.AI_mock_interviewer.dto.request;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateInterviewRequest {

    /** Vị trí ứng tuyển hoặc chủ đề (vd: "Java Core", "Spring Boot Developer"). */
    @NotBlank(message = "INVALID_INTERVIEW_REQUEST")
    String position;

    /** EASY | MEDIUM | HARD. Mặc định MEDIUM nếu null. */
    DifficultyEnum difficulty;

    /** TECHNICAL | BEHAVIORAL | CODING. Mặc định TECHNICAL nếu null. */
    InterviewTypeEnum interviewType;

    @Min(value = 1, message = "INVALID_INTERVIEW_REQUEST")
    @Max(value = 30, message = "INVALID_INTERVIEW_REQUEST")
    @Builder.Default
    Integer totalQuestions = 5;

    /** Nội dung CV dạng text (tuỳ chọn, cho luồng phỏng vấn theo CV/JD). */
    String resumeText;

    /** Nội dung JD dạng text (tuỳ chọn). */
    String jdText;

    /** Tiêu đề công việc hiển thị (tuỳ chọn, dùng cho luồng CV/JD). */
    String jobTitle;
}
