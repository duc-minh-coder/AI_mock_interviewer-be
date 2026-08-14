package com.example.AI_mock_interviewer.service.ai;

/**
 * Ném ra khi vượt quá hạn mức gọi Gemini (theo phút hoặc theo ngày) và không thể chờ thêm.
 */
public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String message) {
        super(message);
    }
}
