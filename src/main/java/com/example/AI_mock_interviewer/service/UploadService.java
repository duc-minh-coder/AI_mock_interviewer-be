package com.example.AI_mock_interviewer.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.example.AI_mock_interviewer.dto.response.UploadResponse;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class UploadService {
    private final Cloudinary cloudinary;

    public UploadResponse uploadImage(MultipartFile file) {
        // 1. Validate file
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED); // Hoặc tạo lỗi FILE_IS_EMPTY
        }

        try {
            // 2. Upload lên Cloudinary
            // Tạo tên file ngẫu nhiên để tránh trùng lặp, hoặc dùng tên gốc
            String originalFilename = file.getOriginalFilename();
            String publicId = "img_" + UUID.randomUUID().toString();

            Map uploadResult = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "general_images", // Đặt tên folder bạn muốn lưu trên Cloudinary
                            "public_id", publicId,
                            "resource_type", "image"
                    )
            );

            // 3. Trả về kết quả
            return UploadResponse.builder()
                    .url((String) uploadResult.get("secure_url"))
                    .publicId((String) uploadResult.get("public_id"))
                    .build();

        } catch (IOException e) {
            log.error("Upload image failed: {}", e.getMessage());
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }
}
