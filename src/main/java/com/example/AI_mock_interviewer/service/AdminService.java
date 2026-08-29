package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.Pagination;
import com.example.AI_mock_interviewer.dto.response.AdminInterviewSessionResponse;
import com.example.AI_mock_interviewer.dto.response.AdminQuestionAnswerResponse;
import com.example.AI_mock_interviewer.dto.response.UserResponse;
import com.example.AI_mock_interviewer.entity.Answers;
import com.example.AI_mock_interviewer.entity.InterviewQuestions;
import com.example.AI_mock_interviewer.entity.InterviewSessions;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.AnswerRepository;
import com.example.AI_mock_interviewer.repository.InterviewQuestionRepository;
import com.example.AI_mock_interviewer.repository.InterviewSessionRepository;
import com.example.AI_mock_interviewer.repository.UserRepository;
import com.example.AI_mock_interviewer.utils.SecurityUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdminService {
    UserRepository userRepository;
    InterviewSessionRepository sessionRepository;
    InterviewQuestionRepository questionRepository;
    AnswerRepository answerRepository;

    @Transactional(readOnly = true)
    public ApiResponse<List<UserResponse>> listUsers(int page, int size) {
        ensureAdmin();

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Users> userPage = userRepository.findAll(pageable);
        List<UserResponse> data = userPage.getContent().stream().map(this::toUserResponse).toList();

        return ApiResponse.<List<UserResponse>>builder()
                .code(200)
                .message("Lấy danh sách người dùng thành công")
                .result(data)
                .pagination(buildPagination(userPage))
                .build();
    }

    @Transactional(readOnly = true)
    public ApiResponse<List<AdminInterviewSessionResponse>> listInterviewRecords(int page, int size) {
        ensureAdmin();

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<InterviewSessions> recordPage = sessionRepository.findAll(pageable);
        List<AdminInterviewSessionResponse> data = recordPage.getContent().stream()
                .map(this::toInterviewRecord)
                .toList();

        return ApiResponse.<List<AdminInterviewSessionResponse>>builder()
                .code(200)
                .message("Lấy danh sách câu hỏi và câu trả lời người dùng thành công")
                .result(data)
                .pagination(buildPagination(recordPage))
                .build();
    }

    private void ensureAdmin() {
        if (!SecurityUtils.isAdmin()) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }
    }

    private Pagination buildPagination(Page<?> page) {
        return Pagination.builder()
                .total((int) page.getTotalElements())
                .per_page(page.getSize())
                .current_page(page.getNumber() + 1)
                .last_page(page.getTotalPages())
                .from(page.getNumber() * page.getSize() + 1)
                .to(Math.min((page.getNumber() + 1) * page.getSize(), (int) page.getTotalElements()))
                .build();
    }

    private UserResponse toUserResponse(Users user) {
        return UserResponse.builder()
                .id(user.getId())
                .mailAccount(user.getIdentity() != null ? user.getIdentity().getProviderUserId() : user.getContactEmail())
                .fullName(user.getFullName())
                .contactEmail(user.getContactEmail())
                .contactPhone(user.getContactPhone())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getUserRole() != null ? user.getUserRole().getCode() : "USER")
                .accountVerified(user.isVerified())
                .identityVerified(user.getIdentity() != null && Boolean.TRUE.equals(user.getIdentity().getVerified()))
                .createdAt(user.getCreatedAt())
                .build();
    }

    private AdminInterviewSessionResponse toInterviewRecord(InterviewSessions session) {
        Users user = session.getUser();
        List<InterviewQuestions> questions = questionRepository.findBySessionIdOrderByQuestionNumberAsc(session.getId());

        return AdminInterviewSessionResponse.builder()
                .sessionId(session.getId())
                .userId(user.getId())
                .userName(user.getFullName())
                .userEmail(user.getContactEmail())
                .position(session.getPosition())
                .jobTitle(session.getJobTitle())
                .status(session.getStatus() != null ? session.getStatus().name() : null)
                .totalQuestions(session.getTotalQuestions())
                .answeredQuestions(session.getAnsweredQuestions())
                .totalScore(session.getTotalScore())
                .createdAt(session.getCreatedAt())
                .completedAt(session.getCompletedAt())
                .questions(questions.stream().map(this::toQuestionAnswer).toList())
                .build();
    }

    private AdminQuestionAnswerResponse toQuestionAnswer(InterviewQuestions question) {
        Answers answer = answerRepository.findByQuestionId(question.getId()).orElse(null);

        return AdminQuestionAnswerResponse.builder()
                .questionId(question.getId())
                .questionNumber(question.getQuestionNumber())
                .questionText(question.getQuestionText())
                .difficulty(question.getDifficulty() != null ? question.getDifficulty().name() : null)
                .answerText(answer != null ? answer.getAnswerText() : null)
                .score(answer != null ? answer.getScore() : null)
                .feedback(answer != null ? answer.getFeedback() : null)
                .strengths(answer != null ? answer.getStrengths() : null)
                .weaknesses(answer != null ? answer.getWeaknesses() : null)
                .modelAnswer(answer != null ? answer.getModelAnswer() : null)
                .evaluatedAt(answer != null ? answer.getCreatedAt() : null)
                .build();
    }
}
