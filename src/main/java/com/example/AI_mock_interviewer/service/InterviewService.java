package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.request.CreateInterviewRequest;
import com.example.AI_mock_interviewer.dto.request.SubmitAnswerRequest;
import com.example.AI_mock_interviewer.dto.response.*;
import com.example.AI_mock_interviewer.entity.*;
import com.example.AI_mock_interviewer.enums.InterviewSessionStatusEnum;
import com.example.AI_mock_interviewer.enums.QuestionTypeEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.*;
import com.example.AI_mock_interviewer.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterviewService {

    private final InterviewSessionRepository interviewSessionRepository;
    private final InterviewQuestionRepository interviewQuestionRepository;
    private final AnswerRepository answerRepository;
    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final UserService userService;
    private final MockAIService mockAIService;

    @Transactional
    public InterviewSessionResponse createInterview(CreateInterviewRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Users user = userService.getUserById(userId);

        // Validate resume and job description belong to user
        Resumes resume = validateResumeOwnership(request.getResumeId(), userId);
        JobDescriptions jobDescription = validateJobDescriptionOwnership(request.getJobDescriptionId(), userId);

        // Create interview session
        InterviewSessions session = InterviewSessions.builder()
                .user(user)
                .resume(resume)
                .jobDescription(jobDescription)
                .position(request.getPosition())
                .difficulty(request.getDifficulty())
                .interviewType(request.getInterviewType())
                .totalQuestions(request.getTotalQuestions())
                .answeredQuestions(0)
                .status(InterviewSessionStatusEnum.CREATED)
                .build();

        InterviewSessions savedSession = interviewSessionRepository.save(session);
        log.info("Interview session created with id: {}", savedSession.getId());

        // Generate first question
        String firstQuestion = mockAIService.generateFirstQuestion(
                resume.getParsedContent(),
                jobDescription.getContent(),
                request.getDifficulty().toString()
        );

        // Save first question
        InterviewQuestions question = InterviewQuestions.builder()
                .session(savedSession)
                .questionNumber(1)
                .questionText(firstQuestion)
                .questionType(QuestionTypeEnum.OPEN_ENDED)
                .difficulty(request.getDifficulty())
                .isFollowUp(false)
                .build();

        interviewQuestionRepository.save(question);

        return mapToResponse(savedSession);
    }

    @Transactional(readOnly = true)
    public List<InterviewSessionResponse> getUserInterviews() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<InterviewSessions> sessions = interviewSessionRepository.findByUserId(userId);
        return sessions.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InterviewSessionResponse getInterviewById(Long sessionId) {
        InterviewSessions session = interviewSessionRepository.findById(sessionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        // Verify ownership
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!session.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return mapToResponse(session);
    }

    @Transactional
    public InterviewSessionResponse startInterview(Long sessionId) {
        InterviewSessions session = interviewSessionRepository.findById(sessionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        // Verify ownership
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!session.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        if (session.getStatus() != InterviewSessionStatusEnum.CREATED) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        session.setStatus(InterviewSessionStatusEnum.IN_PROGRESS);
        session.setStartedAt(Instant.now());
        InterviewSessions updatedSession = interviewSessionRepository.save(session);

        log.info("Interview session {} started", sessionId);
        return mapToResponse(updatedSession);
    }

    @Transactional
    public SubmitAnswerResponse submitAnswer(Long sessionId, Long questionId, SubmitAnswerRequest request) {
        // Verify session and question ownership
        InterviewSessions session = validateSessionOwnership(sessionId);
        InterviewQuestions question = interviewQuestionRepository.findById(questionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        if (!question.getSession().getId().equals(sessionId)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Save answer
        Answers answer = Answers.builder()
                .question(question)
                .answerText(request.getAnswerText())
                .build();

        // Evaluate answer using AI service
        SubmitAnswerResponse aiEvaluation = mockAIService.evaluateAnswer(
                question.getQuestionText(),
                request.getAnswerText(),
                session.getDifficulty().toString()
        );

        // Save answer with scores
        answer.setScore(aiEvaluation.getScore());
        answer.setFeedback(aiEvaluation.getFeedback());
        answer.setStrengths(String.join(",", aiEvaluation.getStrengths()));
        answer.setWeaknesses(String.join(",", aiEvaluation.getWeaknesses()));
        answer.setModelAnswer(aiEvaluation.getModelAnswer());

        answerRepository.save(answer);

        // Update session
        Integer answeredQuestions = session.getAnsweredQuestions() + 1;
        session.setAnsweredQuestions(answeredQuestions);

        // Calculate average score
        if (session.getTotalScore() == null) {
            session.setTotalScore(aiEvaluation.getScore());
        } else {
            BigDecimal average = session.getTotalScore()
                    .add(aiEvaluation.getScore())
                    .divide(new BigDecimal(answeredQuestions), 2, BigDecimal.ROUND_HALF_UP);
            session.setTotalScore(average);
        }

        interviewSessionRepository.save(session);

        log.info("Answer submitted for question {} in session {}", questionId, sessionId);

        return aiEvaluation;
    }

    @Transactional
    public InterviewSessionResponse completeInterview(Long sessionId) {
        InterviewSessions session = validateSessionOwnership(sessionId);

        if (session.getStatus() != InterviewSessionStatusEnum.IN_PROGRESS) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        session.setStatus(InterviewSessionStatusEnum.COMPLETED);
        session.setCompletedAt(Instant.now());
        InterviewSessions updatedSession = interviewSessionRepository.save(session);

        log.info("Interview session {} completed", sessionId);
        return mapToResponse(updatedSession);
    }

    @Transactional(readOnly = true)
    public InterviewResultResponse getInterviewResult(Long sessionId) {
        InterviewSessions session = validateSessionOwnership(sessionId);

        List<InterviewQuestions> questions = interviewQuestionRepository.findBySessionId(sessionId);
        List<InterviewQuestionResponse> questionResponses = questions.stream()
                .map(this::mapQuestionToResponse)
                .collect(Collectors.toList());

        // Calculate strengths and weaknesses
        List<String> allStrengths = questions.stream()
                .flatMap(q -> {
                    Answers answer = answerRepository.findByQuestionId(q.getId()).orElse(null);
                    return answer != null && answer.getStrengths() != null 
                            ? java.util.Arrays.stream(answer.getStrengths().split(",")) 
                            : java.util.stream.Stream.empty();
                })
                .collect(Collectors.toList());

        List<String> allWeaknesses = questions.stream()
                .flatMap(q -> {
                    Answers answer = answerRepository.findByQuestionId(q.getId()).orElse(null);
                    return answer != null && answer.getWeaknesses() != null 
                            ? java.util.Arrays.stream(answer.getWeaknesses().split(",")) 
                            : java.util.stream.Stream.empty();
                })
                .collect(Collectors.toList());

        String overallFeedback = mockAIService.calculateOverallFeedback(
                session.getTotalScore() != null ? session.getTotalScore().doubleValue() : 0.0
        );

        return InterviewResultResponse.builder()
                .sessionId(session.getId())
                .position(session.getPosition())
                .totalScore(session.getTotalScore())
                .totalQuestions(session.getTotalQuestions())
                .answeredQuestions(session.getAnsweredQuestions())
                .questions(questionResponses)
                .overallFeedback(overallFeedback)
                .strengths(allStrengths)
                .weaknesses(allWeaknesses)
                .build();
    }

    // Helper methods
    private Resumes validateResumeOwnership(Long resumeId, UUID userId) {
        Resumes resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));
        if (!resume.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        return resume;
    }

    private JobDescriptions validateJobDescriptionOwnership(Long jobDescriptionId, UUID userId) {
        JobDescriptions jobDescription = jobDescriptionRepository.findById(jobDescriptionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));
        if (!jobDescription.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        return jobDescription;
    }

    private InterviewSessions validateSessionOwnership(Long sessionId) {
        InterviewSessions session = interviewSessionRepository.findById(sessionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!session.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        return session;
    }

    private InterviewSessionResponse mapToResponse(InterviewSessions session) {
        return InterviewSessionResponse.builder()
                .id(session.getId())
                .position(session.getPosition())
                .difficulty(session.getDifficulty())
                .interviewType(session.getInterviewType())
                .totalQuestions(session.getTotalQuestions())
                .answeredQuestions(session.getAnsweredQuestions())
                .totalScore(session.getTotalScore())
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .completedAt(session.getCompletedAt())
                .createdAt(session.getCreatedAt())
                .build();
    }

    private InterviewQuestionResponse mapQuestionToResponse(InterviewQuestions question) {
        return InterviewQuestionResponse.builder()
                .id(question.getId())
                .questionNumber(question.getQuestionNumber())
                .questionText(question.getQuestionText())
                .questionType(question.getQuestionType())
                .difficulty(question.getDifficulty())
                .isFollowUp(question.getIsFollowUp())
                .createdAt(question.getCreatedAt())
                .build();
    }
}
