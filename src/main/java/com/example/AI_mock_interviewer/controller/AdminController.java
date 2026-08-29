package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.response.AdminInterviewSessionResponse;
import com.example.AI_mock_interviewer.dto.response.UserResponse;
import com.example.AI_mock_interviewer.service.AdminService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdminController {
    AdminService adminService;

    @GetMapping("/users")
    public ApiResponse<List<UserResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return adminService.listUsers(page, size);
    }

    @GetMapping("/interviews")
    public ApiResponse<List<AdminInterviewSessionResponse>> listInterviewRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return adminService.listInterviewRecords(page, size);
    }

    @GetMapping("/questions")
    public ApiResponse<List<AdminInterviewSessionResponse>> listQuestionsAndAnswers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return adminService.listInterviewRecords(page, size);
    }
}
