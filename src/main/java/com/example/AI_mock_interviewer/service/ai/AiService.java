package com.example.AI_mock_interviewer.service.ai;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import com.example.AI_mock_interviewer.service.ai.dto.AnswerEvaluation;
import com.example.AI_mock_interviewer.service.ai.dto.GeneratedQuestion;

import java.util.List;

/**
 * Trừu tượng hoá lớp AI sinh câu hỏi & chấm điểm phỏng vấn.
 * Cài đặt mặc định: {@link GeminiAiService}.
 */
public interface AiService {

    /**
     * Sinh danh sách câu hỏi phỏng vấn.
     *
     * @param position   vị trí ứng tuyển / chủ đề (vd: "Backend Java Intern", "Spring Boot")
     * @param difficulty độ khó
     * @param type       loại phỏng vấn (TECHNICAL / BEHAVIORAL / CODING)
     * @param count      số câu hỏi cần sinh
     * @param resumeText nội dung CV (có thể null)
     * @param jdText     nội dung JD (có thể null)
     */
    List<GeneratedQuestion> generateQuestions(
            String position,
            DifficultyEnum difficulty,
            InterviewTypeEnum type,
            int count,
            String resumeText,
            String jdText
    );

    GeneratedQuestion generateNextQuestion(
            String position,
            DifficultyEnum difficulty,
            InterviewTypeEnum type,
            String previousQuestionText,
            String previousAnswerText
    );

    /**
     * Chấm điểm một câu trả lời.
     *
     * @param position     vị trí / chủ đề của buổi phỏng vấn
     * @param questionText nội dung câu hỏi
     * @param answerText   câu trả lời của ứng viên
     * @param difficulty   độ khó của câu hỏi
     */
    AnswerEvaluation evaluateAnswer(
            String position,
            String questionText,
            String answerText,
            DifficultyEnum difficulty
    );
}
