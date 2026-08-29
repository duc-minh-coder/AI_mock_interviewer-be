package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.response.*;
import com.example.AI_mock_interviewer.entity.Answers;
import com.example.AI_mock_interviewer.entity.InterviewQuestions;
import com.example.AI_mock_interviewer.entity.InterviewSessions;
import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.AnswerRepository;
import com.example.AI_mock_interviewer.repository.InterviewQuestionRepository;
import com.example.AI_mock_interviewer.repository.InterviewSessionRepository;
import com.example.AI_mock_interviewer.service.ai.GeminiAiService;
import com.example.AI_mock_interviewer.service.ai.dto.AnswerEvaluation;
import com.example.AI_mock_interviewer.service.ai.dto.GeneratedQuestion;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EvaluationService {
    AnswerRepository answerRepository;
    InterviewSessionRepository sessionRepository;
    InterviewQuestionRepository questionRepository;
    GeminiAiService aiService;
    SimpMessagingTemplate messagingTemplate;

    // LUỒNG 1: CHẤM ĐIỂM (Chạy mất 3-5 giây)
    @Async
    @Transactional
    public void evaluateAnswerAsync(Long sessionId, Long answerId, String position,
                                    String questionText, String userAnswer,
                                    DifficultyEnum difficulty) {
        try {
            AnswerEvaluation eval = aiService.evaluateAnswer(position, questionText, userAnswer, difficulty);

            Answers answer = answerRepository.findById(answerId).orElseThrow();
            answer.setScore(eval.getScore());
            answer.setFeedback(eval.getFeedback());
            answer.setStrengths(eval.getStrengths());
            answer.setWeaknesses(eval.getWeaknesses());
            answer.setModelAnswer(eval.getModelAnswer());
            answerRepository.save(answer);

            // Lấy session và cập nhật điểm trung bình
            InterviewSessions session = sessionRepository.findById(sessionId).orElseThrow();
            updateSessionTotalScore(session, eval.getScore());

            // Bọc kết quả thành DTO chuẩn bằng hàm toEvaluationResponse đã có
            AnswerEvaluationResponse responseDTO = toEvaluationResponse(answer, answer.getQuestion().getId());

            // Bắn điểm về cho FE
            WsMessageWrapper<Object> payload = new WsMessageWrapper<>("EVALUATION_RESULT", responseDTO);
            messagingTemplate.convertAndSend("/topic/session/" + sessionId, payload);

        } catch (Exception e) {
            log.error("Lỗi chấm điểm: ", e);
        }
    }

    // LUỒNG 2: SINH CÂU HỎI TIẾP THEO (Chạy mất 2-4 giây)
    @Async
    @Transactional
    public void generateNextQuestionAsync(Long sessionId, String position,
                                          com.example.AI_mock_interviewer.enums.DifficultyEnum difficulty,
                                          com.example.AI_mock_interviewer.enums.InterviewTypeEnum type,
                                          String previousQuestionText, String previousAnswerText,
                                          int nextQuestionNumber) {
        try {
            // 1. Gọi AI sinh câu hỏi động
            GeneratedQuestion generated = aiService.generateNextQuestion(
                    position, difficulty, type, previousQuestionText, previousAnswerText
            );

            InterviewSessions session = sessionRepository.findById(sessionId).orElseThrow();

            // 2. Lưu câu hỏi mới vào DB
            InterviewQuestions nextQuestion = InterviewQuestions.builder()
                    .session(session)
                    .questionNumber(nextQuestionNumber)
                    .questionText(generated.getQuestionText())
                    .questionType(generated.getQuestionType())
                    .difficulty(generated.getDifficulty())
                    .isFollowUp(true) // Đánh dấu đây là câu hỏi động
                    .build();
            nextQuestion = questionRepository.save(nextQuestion);

            // 3. Bắn câu hỏi mới về cho FE ngay lập tức
            QuestionResponse response = QuestionResponse.builder()
                    .id(nextQuestion.getId())
                    .questionNumber(nextQuestion.getQuestionNumber())
                    .questionText(nextQuestion.getQuestionText())
                    .questionType(nextQuestion.getQuestionType())
                    .difficulty(nextQuestion.getDifficulty())
                    .build();

            WsMessageWrapper<QuestionResponse> payload = new WsMessageWrapper<>("NEXT_QUESTION", response);
            messagingTemplate.convertAndSend("/topic/session/" + sessionId, payload);

        } catch (Exception e) {
            log.error("Lỗi sinh câu hỏi: ", e);
        }
    }

    private void updateSessionTotalScore(InterviewSessions session, BigDecimal newScore) {
        int prevAnswered = session.getAnsweredQuestions() == null ? 0 : session.getAnsweredQuestions();
        // Trừ 1 vì answeredQuestions đã được +1 ở luồng chính trước khi gọi AI
        int actualPrevAnswered = Math.max(0, prevAnswered - 1);

        BigDecimal prevAvg = session.getTotalScore() == null ? BigDecimal.ZERO : session.getTotalScore();
        BigDecimal currentScore = newScore == null ? BigDecimal.ZERO : newScore;

        BigDecimal sum = prevAvg.multiply(BigDecimal.valueOf(actualPrevAnswered)).add(currentScore);
        BigDecimal newAvg = sum.divide(BigDecimal.valueOf(prevAnswered), 2, RoundingMode.HALF_UP);

        session.setTotalScore(newAvg);
        sessionRepository.save(session);
    }

    private QuestionResponse toQuestionResponse(InterviewQuestions q) {
        Answers answer = q.getAnswer();
        return QuestionResponse.builder()
                .id(q.getId())
                .questionNumber(q.getQuestionNumber())
                .questionText(q.getQuestionText())
                .questionType(q.getQuestionType())
                .difficulty(q.getDifficulty())
                .answered(answer != null)
                .evaluation(answer != null ? toEvaluationResponse(answer, q.getId()) : null)
                .build();
    }

    private AnswerEvaluationResponse toEvaluationResponse(Answers a, Long questionId) {
        return AnswerEvaluationResponse.builder()
                .answerId(a.getId())
                .questionId(questionId)
                .answerText(a.getAnswerText())
                .score(a.getScore())
                .feedback(a.getFeedback())
                .strengths(a.getStrengths())
                .weaknesses(a.getWeaknesses())
                .modelAnswer(a.getModelAnswer())
                .evaluatedAt(a.getCreatedAt())
                .build();
    }
}
