package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.request.CreateResumeRequest;
import com.example.AI_mock_interviewer.dto.response.ResumeResponse;
import com.example.AI_mock_interviewer.entity.Resumes;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.ResumeRepository;
import com.example.AI_mock_interviewer.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserService userService;

    @Transactional
    public ResumeResponse createResume(CreateResumeRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Users user = userService.getUserById(userId);

        Resumes resume = Resumes.builder()
                .user(user)
                .fileName(request.getFileName())
                .fileUrl(request.getFileUrl())
                .parsedContent(request.getParsedContent())
                .build();

        Resumes savedResume = resumeRepository.save(resume);
        log.info("Resume created with id: {}", savedResume.getId());

        return mapToResponse(savedResume);
    }

    @Transactional(readOnly = true)
    public List<ResumeResponse> getUserResumes() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<Resumes> resumes = resumeRepository.findByUserId(userId);
        return resumes.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ResumeResponse getResumeById(Long resumeId) {
        Resumes resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        // Verify ownership
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!resume.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return mapToResponse(resume);
    }

    @Transactional
    public void deleteResume(Long resumeId) {
        Resumes resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        // Verify ownership
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!resume.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        resumeRepository.delete(resume);
        log.info("Resume deleted with id: {}", resumeId);
    }

    private ResumeResponse mapToResponse(Resumes resume) {
        return ResumeResponse.builder()
                .id(resume.getId())
                .fileName(resume.getFileName())
                .fileUrl(resume.getFileUrl())
                .parsedContent(resume.getParsedContent())
                .createdAt(resume.getCreatedAt())
                .updatedAt(resume.getUpdatedAt())
                .build();
    }
}
