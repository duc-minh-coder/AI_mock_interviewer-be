package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.request.CreateInterviewRequest;
import com.example.AI_mock_interviewer.dto.request.SubmitAnswerRequest;
import com.example.AI_mock_interviewer.dto.response.InterviewSessionResponse;
import com.example.AI_mock_interviewer.dto.response.InterviewResultResponse;
import com.example.AI_mock_interviewer.dto.response.SubmitAnswerResponse;
import com.example.AI_mock_interviewer.service.InterviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping
    public ResponseEntity<ApiResponse<InterviewSessionResponse>> createInterview(@RequestBody CreateInterviewRequest request) {
        InterviewSessionResponse response = interviewService.createInterview(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<InterviewSessionResponse>builder()
                        .code(201)
                        .message("Interview session created successfully")
                        .result(response)
                        .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<InterviewSessionResponse>>> getUserInterviews() {
        List<InterviewSessionResponse> responses = interviewService.getUserInterviews();
        return ResponseEntity.ok(ApiResponse.<List<InterviewSessionResponse>>builder()
                .code(200)
                .message("Interview sessions retrieved successfully")
                .result(responses)
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InterviewSessionResponse>> getInterviewById(@PathVariable Long id) {
        InterviewSessionResponse response = interviewService.getInterviewById(id);
        return ResponseEntity.ok(ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .message("Interview session retrieved successfully")
                .result(response)
                .build());
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<InterviewSessionResponse>> startInterview(@PathVariable Long id) {
        InterviewSessionResponse response = interviewService.startInterview(id);
        return ResponseEntity.ok(ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .message("Interview session started successfully")
                .result(response)
                .build());
    }

    @PostMapping("/{sessionId}/questions/{questionId}/answer")
    public ResponseEntity<ApiResponse<SubmitAnswerResponse>> submitAnswer(
            @PathVariable Long sessionId,
            @PathVariable Long questionId,
            @RequestBody SubmitAnswerRequest request) {
        SubmitAnswerResponse response = interviewService.submitAnswer(sessionId, questionId, request);
        return ResponseEntity.ok(ApiResponse.<SubmitAnswerResponse>builder()
                .code(200)
                .message("Answer submitted successfully")
                .result(response)
                .build());
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<InterviewSessionResponse>> completeInterview(@PathVariable Long id) {
        InterviewSessionResponse response = interviewService.completeInterview(id);
        return ResponseEntity.ok(ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .message("Interview session completed successfully")
                .result(response)
                .build());
    }

    @GetMapping("/{id}/result")
    public ResponseEntity<ApiResponse<InterviewResultResponse>> getInterviewResult(@PathVariable Long id) {
        InterviewResultResponse response = interviewService.getInterviewResult(id);
        return ResponseEntity.ok(ApiResponse.<InterviewResultResponse>builder()
                .code(200)
                .message("Interview result retrieved successfully")
                .result(response)
                .build());
    }
}
