package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.request.CreateInterviewRequest;
import com.example.AI_mock_interviewer.dto.request.SubmitAnswerRequest;
import com.example.AI_mock_interviewer.dto.response.AnswerEvaluationResponse;
import com.example.AI_mock_interviewer.dto.response.DashboardStatsResponse;
import com.example.AI_mock_interviewer.dto.response.InterviewSessionResponse;
import com.example.AI_mock_interviewer.dto.response.InterviewSummaryResponse;
import com.example.AI_mock_interviewer.service.FileService;
import com.example.AI_mock_interviewer.service.InterviewService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InterviewController {
    FileService fileService;
    InterviewService interviewService;

    /** Tạo buổi phỏng vấn mới (AI sinh câu hỏi). */
    @PostMapping
    public ApiResponse<InterviewSessionResponse> create(@RequestBody @Valid CreateInterviewRequest request) {
        return ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .message("Tạo buổi phỏng vấn thành công")
                .result(interviewService.createSession(request))
                .build();
    }

    @PostMapping(value = "/create-with-cv", consumes = {"multipart/form-data"})
    public ApiResponse<InterviewSessionResponse> createWithCv(
            @RequestParam("cvFile") MultipartFile cvFile,
            @RequestParam("jdText") String jdText,
            @RequestParam("position") String position
            // ... thêm các param khác như difficulty, type
    ) {
        // 1. Dùng FileService đọc PDF thành Text
        String resumeText = fileService.extractTextFromPdf(cvFile);

        // 2. Tạo Request object đưa vào Service cũ của bạn
        CreateInterviewRequest request = new CreateInterviewRequest();
        request.setPosition(position);
        request.setResumeText(resumeText); // <--- Nhét text CV vào đây
        request.setJdText(jdText);         // <--- Nhét text JD vào đây

        // Bạn có thể lưu thêm thông tin vào bảng Resumes và JobDescriptions ở đây nếu muốn tracking

        // 3. Gọi hàm tạo session cũ của bạn (Nó sẽ tự đẩy resumeText và jdText vào prompt của Gemini)
        return ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .message("Tạo buổi phỏng vấn thành công")
                .result(interviewService.createSession(request))
                .build();
    }

    /** Danh sách buổi phỏng vấn của tôi. */
    @GetMapping
    public ApiResponse<List<InterviewSummaryResponse>> list() {
        return ApiResponse.<List<InterviewSummaryResponse>>builder()
                .code(200)
                .result(interviewService.listMySessions())
                .build();
    }

    /** Thống kê tổng quan cho dashboard. */
    @GetMapping("/stats")
    public ApiResponse<DashboardStatsResponse> stats() {
        return ApiResponse.<DashboardStatsResponse>builder()
                .code(200)
                .result(interviewService.getStats())
                .build();
    }

    /** Chi tiết một buổi phỏng vấn (kèm câu hỏi + đánh giá). */
    @GetMapping("/{id}")
    public ApiResponse<InterviewSessionResponse> detail(@PathVariable Long id) {
        return ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .result(interviewService.getSession(id))
                .build();
    }

    /** Nộp câu trả lời cho một câu hỏi và nhận đánh giá của AI. */
    @PostMapping("/{id}/answers")
    public ApiResponse<AnswerEvaluationResponse> submitAnswer(
            @PathVariable Long id,
            @RequestBody @Valid SubmitAnswerRequest request) {
        return ApiResponse.<AnswerEvaluationResponse>builder()
                .code(200)
                .message("Đã chấm điểm câu trả lời")
                .result(interviewService.submitAnswer(id, request))
                .build();
    }

    /** Kết thúc buổi phỏng vấn và tổng hợp kết quả. */
    @PostMapping("/{id}/complete")
    public ApiResponse<InterviewSessionResponse> complete(@PathVariable Long id) {
        return ApiResponse.<InterviewSessionResponse>builder()
                .code(200)
                .message("Buổi phỏng vấn đã hoàn tất")
                .result(interviewService.completeSession(id))
                .build();
    }
}
