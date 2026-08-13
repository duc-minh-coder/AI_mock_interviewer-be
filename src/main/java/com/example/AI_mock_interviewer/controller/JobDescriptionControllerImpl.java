package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.request.CreateJobDescriptionRequest;
import com.example.AI_mock_interviewer.dto.response.JobDescriptionResponse;
import com.example.AI_mock_interviewer.service.JobDescriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/job-descriptions")
@RequiredArgsConstructor
public class JobDescriptionControllerImpl {

    private final JobDescriptionService jobDescriptionService;

    @PostMapping
    public ResponseEntity<ApiResponse<JobDescriptionResponse>> createJobDescription(@RequestBody CreateJobDescriptionRequest request) {
        JobDescriptionResponse response = jobDescriptionService.createJobDescription(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<JobDescriptionResponse>builder()
                        .code(201)
                        .message("Job description created successfully")
                        .result(response)
                        .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<JobDescriptionResponse>>> getUserJobDescriptions() {
        List<JobDescriptionResponse> responses = jobDescriptionService.getUserJobDescriptions();
        return ResponseEntity.ok(ApiResponse.<List<JobDescriptionResponse>>builder()
                .code(200)
                .message("Job descriptions retrieved successfully")
                .result(responses)
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobDescriptionResponse>> getJobDescriptionById(@PathVariable Long id) {
        JobDescriptionResponse response = jobDescriptionService.getJobDescriptionById(id);
        return ResponseEntity.ok(ApiResponse.<JobDescriptionResponse>builder()
                .code(200)
                .message("Job description retrieved successfully")
                .result(response)
                .build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteJobDescription(@PathVariable Long id) {
        jobDescriptionService.deleteJobDescription(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .code(200)
                .message("Job description deleted successfully")
                .build());
    }
}
