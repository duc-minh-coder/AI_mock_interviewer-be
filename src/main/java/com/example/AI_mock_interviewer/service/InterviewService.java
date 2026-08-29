package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.request.CreateInterviewRequest;
import com.example.AI_mock_interviewer.dto.request.SubmitAnswerRequest;
import com.example.AI_mock_interviewer.dto.response.*;
import com.example.AI_mock_interviewer.entity.Answers;
import com.example.AI_mock_interviewer.entity.InterviewQuestions;
import com.example.AI_mock_interviewer.entity.InterviewSessions;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewSessionStatusEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.AnswerRepository;
import com.example.AI_mock_interviewer.repository.InterviewQuestionRepository;
import com.example.AI_mock_interviewer.repository.InterviewSessionRepository;
import com.example.AI_mock_interviewer.repository.UserRepository;
import com.example.AI_mock_interviewer.service.ai.AiService;
import com.example.AI_mock_interviewer.service.ai.dto.AnswerEvaluation;
import com.example.AI_mock_interviewer.service.ai.dto.GeneratedQuestion;
import com.example.AI_mock_interviewer.utils.SecurityUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.core5.http.message.AbstractMessageWrapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InterviewService {
    EvaluationService evaluationService;

    InterviewSessionRepository sessionRepository;
    InterviewQuestionRepository questionRepository;
    AnswerRepository answerRepository;
    UserRepository userRepository;

    AiService aiService;

    SimpMessagingTemplate messagingTemplate;

    private final int QUESTION_CNT = 5;

    // ==================== TẠO BUỔI PHỎNG VẤN ====================
    @Transactional
    public InterviewSessionResponse createSession(CreateInterviewRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Users user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        DifficultyEnum difficulty = request.getDifficulty() != null
                ? request.getDifficulty() : DifficultyEnum.MEDIUM;
        InterviewTypeEnum type = request.getInterviewType() != null
                ? request.getInterviewType() : InterviewTypeEnum.TECHNICAL;
        int count = (request.getTotalQuestions() != null && request.getTotalQuestions() > 0)
                ? request.getTotalQuestions() : QUESTION_CNT;

        // 1. Sinh câu hỏi bằng AI ( câu đầu tiên)
        List<GeneratedQuestion> generated = aiService.generateQuestions(
                request.getPosition(), difficulty, type, 1,
                request.getResumeText(), request.getJdText());

        if (generated.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_INTERVIEW_REQUEST);
        }

        // 2. Tạo session
        InterviewSessions session = InterviewSessions.builder()
                .user(user)
                .position(request.getPosition())
                .jobTitle(request.getJobTitle())
                .difficulty(difficulty)
                .interviewType(type)
                .totalQuestions(count)
                .answeredQuestions(0)
                .status(InterviewSessionStatusEnum.IN_PROGRESS)
                .startedAt(Instant.now())
                .build();
        session = sessionRepository.save(session);

        // 3. Lưu câu hỏi
        List<InterviewQuestions> questions = new ArrayList<>();
        int number = 1;
        for (GeneratedQuestion g : generated) {
            InterviewQuestions q = InterviewQuestions.builder()
                    .session(session)
                    .questionNumber(number++)
                    .questionText(g.getQuestionText())
                    .questionType(g.getQuestionType())
                    .difficulty(g.getDifficulty() != null ? g.getDifficulty() : difficulty)
                    .isFollowUp(false)
                    .build();
            questions.add(q);
        }
        questionRepository.saveAll(questions);

        return toSessionResponse(session, questions);
    }

    // ==================== DANH SÁCH BUỔI PHỎNG VẤN ====================
    @Transactional(readOnly = true)
    public List<InterviewSummaryResponse> listMySessions() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    // ==================== CHI TIẾT BUỔI PHỎNG VẤN ====================
    @Transactional(readOnly = true)
    public InterviewSessionResponse getSession(Long sessionId) {
        InterviewSessions session = loadOwnedSession(sessionId);
        List<InterviewQuestions> questions =
                questionRepository.findBySessionIdOrderByQuestionNumberAsc(sessionId);
        return toSessionResponse(session, questions);
    }

    // ==================== NỘP CÂU TRẢ LỜI + CHẤM ĐIỂM ====================
    @Transactional
    public AnswerEvaluationResponse submitAnswer(Long sessionId, SubmitAnswerRequest request) {
        InterviewSessions session = loadOwnedSession(sessionId);

        if (session.getStatus() == InterviewSessionStatusEnum.COMPLETED
                || session.getStatus() == InterviewSessionStatusEnum.CANCELLED) {
            throw new AppException(ErrorCode.INTERVIEW_ALREADY_COMPLETED);
        }

        InterviewQuestions question = questionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new AppException(ErrorCode.INTERVIEW_QUESTION_NOT_FOUND));

        if (!question.getSession().getId().equals(sessionId)) {
            throw new AppException(ErrorCode.QUESTION_NOT_IN_SESSION);
        }

        if (answerRepository.existsByQuestionId(question.getId())) {
            throw new AppException(ErrorCode.ANSWER_ALREADY_SUBMITTED);
        }

        String answerText = request.getAnswerText() == null ? "" : request.getAnswerText();

        // Chấm điểm bằng AI
        AnswerEvaluation eval = aiService.evaluateAnswer(
                session.getPosition(), question.getQuestionText(), answerText, question.getDifficulty());

        Answers answer = Answers.builder()
                .question(question)
                .answerText(answerText)
                .score(eval.getScore())
                .feedback(eval.getFeedback())
                .strengths(eval.getStrengths())
                .weaknesses(eval.getWeaknesses())
                .modelAnswer(eval.getModelAnswer())
                .build();
        answer = answerRepository.save(answer);
        question.setAnswer(answer);

        // Cập nhật điểm trung bình chạy dần cho session
        int prevAnswered = session.getAnsweredQuestions() == null ? 0 : session.getAnsweredQuestions();
        BigDecimal prevAvg = session.getTotalScore() == null ? BigDecimal.ZERO : session.getTotalScore();
        BigDecimal score = eval.getScore() == null ? BigDecimal.ZERO : eval.getScore();
        BigDecimal sum = prevAvg.multiply(BigDecimal.valueOf(prevAnswered)).add(score);
        int newAnswered = prevAnswered + 1;
        BigDecimal newAvg = sum.divide(BigDecimal.valueOf(newAnswered), 2, RoundingMode.HALF_UP);

        session.setAnsweredQuestions(newAnswered);
        session.setTotalScore(newAvg);
        sessionRepository.save(session);

        return toEvaluationResponse(answer, question.getId());
    }

//    @Transactional
//    public void submitAnswerAndGetNextQuestion(Long sessionId, Long currentQuestionId, String userAnswerText) {
//        InterviewSessions session = loadOwnedSession(sessionId);
//
//        InterviewQuestions question = questionRepository.findById(currentQuestionId)
//                .orElseThrow(() -> new AppException(ErrorCode.INTERVIEW_QUESTION_NOT_FOUND));
//
//        if (!question.getSession().getId().equals(sessionId)) {
//            throw new AppException(ErrorCode.QUESTION_NOT_IN_SESSION);
//        }
//
//        if (answerRepository.existsByQuestionId(question.getId())) {
//            throw new AppException(ErrorCode.ANSWER_ALREADY_SUBMITTED);
//        }
//
//        String safeAnswerText = userAnswerText == null ? "" : userAnswerText;
//
//        // 1. Lưu câu trả lời ngay lập tức (Để các trường AI trống)
//        Answers answer = Answers.builder()
//                .question(question)
//                .answerText(safeAnswerText)
//                .build();
//        answer = answerRepository.save(answer);
//        question.setAnswer(answer);
//
//        // 2. Tăng số câu đã trả lời lên 1 để luồng chính đi tiếp
//        int newAnswered = (session.getAnsweredQuestions() == null
//                ? 0
//                : session.getAnsweredQuestions()) + 1;
//        session.setAnsweredQuestions(newAnswered);
//        sessionRepository.save(session);
//
//        // 3. Kích hoạt luồng chấm điểm ngầm KHÔNG BLOCKING
//        evaluationService.evaluateAnswerAsync(
//                sessionId,
//                answer.getId(),
//                session.getPosition(),
//                question.getQuestionText(),
//                safeAnswerText,
//                question.getDifficulty()
//        );
//
//        // 4. Quyết định bước tiếp theo (Bắn WebSocket hoặc trả về Response)
//        String destination = "/topic/session" + sessionId;
//
//        if (newAnswered < session.getTotalQuestions()) {
//            int nextQuestionNumber = newAnswered + 1;
//
//            InterviewQuestions interviewQuestion =
//                    questionRepository.findBySessionIdAndQuestionNumber(sessionId, nextQuestionNumber)
//                            .orElseThrow(() -> new AppException(ErrorCode.INTERVIEW_QUESTION_NOT_FOUND));
//
//            QuestionResponse questionResponse = toQuestionResponse(interviewQuestion);
//
//            //  bắn qua fe
//            WsMessageWrapper<QuestionResponse> payload =
//                    new WsMessageWrapper<>("NEXT_QUESTION", questionResponse);
//
//            messagingTemplate.convertAndSend(destination, payload);
//        } else {
//            InterviewQuestions completeQuestion = questionRepository.findBySessionIdAndQuestionNumber(sessionId, session.getTotalQuestions())
//                    .orElseThrow(() -> new AppException(ErrorCode.INTERVIEW_QUESTION_NOT_FOUND));
//
//            WsMessageWrapper<QuestionResponse> payload =
//                    new WsMessageWrapper<>("SESSION_COMPLETED", toQuestionResponse(completeQuestion));
//            messagingTemplate.convertAndSend(destination, payload);
//            log.info("Đã hoàn tất toàn bộ câu hỏi cho session {}", sessionId);
//        }
//    }

    @Transactional
    public void submitAnswerAndGetNextQuestion(Long sessionId, Long currentQuestionId, String userAnswerText) {
        InterviewSessions session = loadOwnedSession(sessionId);
        InterviewQuestions question = questionRepository.findById(currentQuestionId).orElseThrow();

        if (answerRepository.existsByQuestionId(question.getId())) {
            throw new AppException(ErrorCode.ANSWER_ALREADY_SUBMITTED);
        }

        String safeAnswerText = userAnswerText == null ? "" : userAnswerText;

        // 1. Lưu câu trả lời ngay lập tức
        Answers answer = Answers.builder()
                .question(question)
                .answerText(safeAnswerText)
                .build();
        answer = answerRepository.save(answer);

        // 2. Tăng số lượng câu đã trả lời
        int newAnswered = (session.getAnsweredQuestions() == null ? 0 : session.getAnsweredQuestions()) + 1;
        session.setAnsweredQuestions(newAnswered);
        sessionRepository.save(session);

        // 3. KÍCH HOẠT LUỒNG 1: Chấm điểm (Chạy ngầm)
        evaluationService.evaluateAnswerAsync(
                sessionId, answer.getId(), session.getPosition(),
                question.getQuestionText(), safeAnswerText, question.getDifficulty()
        );

        // 4. KÍCH HOẠT LUỒNG 2: Sinh câu hỏi mới (Chạy ngầm song song)
        if (newAnswered < session.getTotalQuestions()) {
            int nextQuestionNumber = newAnswered + 1;

            evaluationService.generateNextQuestionAsync(
                    sessionId, session.getPosition(), session.getDifficulty(), session.getInterviewType(),
                    question.getQuestionText(), safeAnswerText, nextQuestionNumber
            );
        } else {
            // Nếu đã đủ số lượng câu, gọi hàm hoàn tất và bắn kết quả về
            InterviewSessionResponse completedSession = completeSession(sessionId);
            WsMessageWrapper<InterviewSessionResponse> payload =
                    new WsMessageWrapper<>("SESSION_COMPLETED", completedSession);
            messagingTemplate.convertAndSend("/topic/session/" + sessionId, payload);
        }
    }

    // ==================== HOÀN TẤT BUỔI PHỎNG VẤN ====================
    @Transactional
    public InterviewSessionResponse completeSession(Long sessionId) {
        InterviewSessions session = loadOwnedSession(sessionId);

        if (session.getStatus() != InterviewSessionStatusEnum.COMPLETED) {
            session.setStatus(InterviewSessionStatusEnum.COMPLETED);
            session.setCompletedAt(Instant.now());
            session.setOverallFeedback(buildOverallFeedback(session.getTotalScore()));
            sessionRepository.save(session);
        }

        List<InterviewQuestions> questions =
                questionRepository.findBySessionIdOrderByQuestionNumberAsc(sessionId);
        return toSessionResponse(session, questions);
    }

    // ==================== THỐNG KÊ DASHBOARD ====================
    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<InterviewSessions> all = sessionRepository.findByUserIdOrderByCreatedAtDesc(userId);

        long completed = 0;
        long questionsAnswered = 0;
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal best = null;
        long scored = 0;

        for (InterviewSessions s : all) {
            if (s.getAnsweredQuestions() != null) {
                questionsAnswered += s.getAnsweredQuestions();
            }
            if (s.getStatus() == InterviewSessionStatusEnum.COMPLETED) {
                completed++;
                BigDecimal score = s.getTotalScore();
                if (score != null) {
                    sum = sum.add(score);
                    scored++;
                    if (best == null || score.compareTo(best) > 0) {
                        best = score;
                    }
                }
            }
        }

        BigDecimal average = scored > 0
                ? sum.divide(BigDecimal.valueOf(scored), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return DashboardStatsResponse.builder()
                .completedInterviews(completed)
                .averageScore(average)
                .bestScore(best != null ? best : BigDecimal.ZERO)
                .questionsAnswered(questionsAnswered)
                .build();
    }

    // ==================== HELPERS ====================
    private InterviewSessions loadOwnedSession(Long sessionId) {
        UUID userId = SecurityUtils.getCurrentUserId();

        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.INTERVIEW_SESSION_NOT_FOUND));
    }

    private String buildOverallFeedback(BigDecimal avg) {
        double v = avg == null ? 0 : avg.doubleValue();
        if (v >= 8.5) {
            return "Xuất sắc! Bạn thể hiện kiến thức vững vàng và trình bày rõ ràng. Hãy tiếp tục duy trì phong độ này.";
        } else if (v >= 7) {
            return "Khá tốt. Bạn nắm được phần lớn kiến thức nền tảng. Hãy bổ sung thêm ví dụ thực tế và chiều sâu kỹ thuật.";
        } else if (v >= 5) {
            return "Đạt mức trung bình. Bạn cần ôn lại các khái niệm cốt lõi và luyện tập trình bày mạch lạc hơn.";
        } else {
            return "Cần cố gắng nhiều hơn. Hãy ôn tập lại kiến thức nền tảng và luyện tập trả lời chi tiết, có ví dụ minh hoạ.";
        }
    }

    private InterviewSessionResponse toSessionResponse(InterviewSessions s, List<InterviewQuestions> questions) {
        List<QuestionResponse> questionResponses = questions.stream()
                .map(this::toQuestionResponse)
                .toList();

        return InterviewSessionResponse.builder()
                .id(s.getId())
                .position(s.getPosition())
                .jobTitle(s.getJobTitle())
                .difficulty(s.getDifficulty())
                .interviewType(s.getInterviewType())
                .totalQuestions(s.getTotalQuestions())
                .answeredQuestions(s.getAnsweredQuestions())
                .totalScore(s.getTotalScore())
                .status(s.getStatus())
                .overallFeedback(s.getOverallFeedback())
                .startedAt(s.getStartedAt())
                .completedAt(s.getCompletedAt())
                .createdAt(s.getCreatedAt())
                .questions(questionResponses)
                .build();
    }

    private InterviewSummaryResponse toSummaryResponse(InterviewSessions s) {
        return InterviewSummaryResponse.builder()
                .id(s.getId())
                .position(s.getPosition())
                .jobTitle(s.getJobTitle())
                .difficulty(s.getDifficulty())
                .interviewType(s.getInterviewType())
                .totalQuestions(s.getTotalQuestions())
                .answeredQuestions(s.getAnsweredQuestions())
                .totalScore(s.getTotalScore())
                .status(s.getStatus())
                .createdAt(s.getCreatedAt())
                .completedAt(s.getCompletedAt())
                .build();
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
