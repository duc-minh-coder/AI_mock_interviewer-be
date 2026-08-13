package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.request.CreateJobDescriptionRequest;
import com.example.AI_mock_interviewer.dto.response.JobDescriptionResponse;
import com.example.AI_mock_interviewer.entity.JobDescriptions;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.JobDescriptionRepository;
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
public class JobDescriptionService {

    private final JobDescriptionRepository jobDescriptionRepository;
    private final UserService userService;

    @Transactional
    public JobDescriptionResponse createJobDescription(CreateJobDescriptionRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Users user = userService.getUserById(userId);

        JobDescriptions jobDescription = JobDescriptions.builder()
                .user(user)
                .title(request.getTitle())
                .companyName(request.getCompanyName())
                .content(request.getContent())
                .build();

        JobDescriptions savedJobDescription = jobDescriptionRepository.save(jobDescription);
        log.info("JobDescription created with id: {}", savedJobDescription.getId());

        return mapToResponse(savedJobDescription);
    }

    @Transactional(readOnly = true)
    public List<JobDescriptionResponse> getUserJobDescriptions() {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<JobDescriptions> jobDescriptions = jobDescriptionRepository.findByUserId(userId);
        return jobDescriptions.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public JobDescriptionResponse getJobDescriptionById(Long jobDescriptionId) {
        JobDescriptions jobDescription = jobDescriptionRepository.findById(jobDescriptionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        // Verify ownership
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!jobDescription.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return mapToResponse(jobDescription);
    }

    @Transactional
    public void deleteJobDescription(Long jobDescriptionId) {
        JobDescriptions jobDescription = jobDescriptionRepository.findById(jobDescriptionId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));

        // Verify ownership
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        if (!jobDescription.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        jobDescriptionRepository.delete(jobDescription);
        log.info("JobDescription deleted with id: {}", jobDescriptionId);
    }

    private JobDescriptionResponse mapToResponse(JobDescriptions jobDescription) {
        return JobDescriptionResponse.builder()
                .id(jobDescription.getId())
                .title(jobDescription.getTitle())
                .companyName(jobDescription.getCompanyName())
                .content(jobDescription.getContent())
                .createdAt(jobDescription.getCreatedAt())
                .updatedAt(jobDescription.getUpdatedAt())
                .build();
    }
}
