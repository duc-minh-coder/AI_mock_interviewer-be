package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.response.UploadResponse;
import com.example.AI_mock_interviewer.service.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {
    private final UploadService mediaService;

    /**
     * API Upload ảnh
     * Endpoint: POST /api/upload/cloudinary
     * Content-Type: multipart/form-data
     */
    @PostMapping(value = "/cloudinary", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadResponse> upload(@RequestPart("file") MultipartFile file) {
        return ApiResponse.<UploadResponse>builder()
                .code(200)
                .result(mediaService.uploadImage(file))
                .build();
    }
}
