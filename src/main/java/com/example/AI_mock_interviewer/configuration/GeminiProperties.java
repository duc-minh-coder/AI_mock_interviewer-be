package com.example.AI_mock_interviewer.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Cấu hình kết nối Google Gemini. Đọc từ application.yaml (prefix: gemini).
 * Nếu apiKey trống, {@code GeminiAiService} sẽ tự động chuyển sang chế độ fallback.
 */
@Data
@Component
@ConfigurationProperties(prefix = "gemini")
public class GeminiProperties {
    private String apiKey = "";
    private String model = "gemini-flash-latest";
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";

    /** Giới hạn số request mỗi phút (free-tier gemini-2.0-flash ~ 15 RPM). */
    private int rpm = 15;

    /** Giới hạn số request mỗi ngày (free-tier ~ 1500 RPD). */
    private int rpd = 1500;

    /** Thời gian tối đa (ms) một request chịu chờ trong hàng đợi throttle trước khi bỏ cuộc -> fallback. */
    private long maxWaitMs = 60_000;

    /** Số lần retry khi gặp 429/5xx. */
    private int maxRetries = 2;

    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }
}
