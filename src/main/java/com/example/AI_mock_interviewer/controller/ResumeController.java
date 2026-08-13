package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.request.CreateResumeRequest;
import com.example.AI_mock_interviewer.dto.response.ResumeResponse;
import com.example.AI_mock_interviewer.service.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping
    public ResponseEntity<ApiResponse<ResumeResponse>> createResume(@RequestBody CreateResumeRequest request) {
        ResumeResponse response = resumeService.createResume(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<ResumeResponse>builder()
                        .code(201)
                        .message("Resume created successfully")
                        .result(response)
                        .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> getUserResumes() {
        List<ResumeResponse> responses = resumeService.getUserResumes();
        return ResponseEntity.ok(ApiResponse.<List<ResumeResponse>>builder()
                .code(200)
                .message("Resumes retrieved successfully")
                .result(responses)
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ResumeResponse>> getResumeById(@PathVariable Long id) {
        ResumeResponse response = resumeService.getResumeById(id);
        return ResponseEntity.ok(ApiResponse.<ResumeResponse>builder()
                .code(200)
                .message("Resume retrieved successfully")
                .result(response)
                .build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteResume(@PathVariable Long id) {
        resumeService.deleteResume(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .code(200)
                .message("Resume deleted successfully")
                .build());
    }
}
