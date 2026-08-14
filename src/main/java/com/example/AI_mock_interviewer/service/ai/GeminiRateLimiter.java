package com.example.AI_mock_interviewer.service.ai;

import com.example.AI_mock_interviewer.configuration.GeminiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Rate limiter cho lời gọi Gemini, bám theo hạn mức free-tier:
 *  - RPM: sliding window 60 giây (mặc định 15).
 *  - RPD: hạn mức theo ngày (mặc định 1500), reset sau mỗi 24 giờ.
 *
 * {@link #acquire()} sẽ chặn (block) request cho tới khi có slot trong cửa sổ phút.
 * Nếu phải chờ lâu hơn {@code maxWaitMs} hoặc đã cạn hạn mức ngày -> ném
 * {@link RateLimitExceededException} để lớp gọi chuyển sang fallback.
 */
@Slf4j
@Component
public class GeminiRateLimiter {

    private static final long WINDOW_MS = 60_000L;
    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    private final GeminiProperties props;

    private final Deque<Long> minuteWindow = new ArrayDeque<>();
    private long dayCount = 0;
    private long dayResetAt = 0;

    public GeminiRateLimiter(GeminiProperties props) {
        this.props = props;
    }

    /**
     * Xin phép gọi Gemini. Chặn cho tới khi có slot hoặc ném lỗi khi quá hạn mức.
     */
    public void acquire() {
        long deadline = System.currentTimeMillis() + Math.max(props.getMaxWaitMs(), 0);

        while (true) {
            long sleepMs;
            synchronized (this) {
                long now = System.currentTimeMillis();

                // Reset hạn mức ngày
                if (now >= dayResetAt) {
                    dayCount = 0;
                    dayResetAt = now + DAY_MS;
                }
                if (props.getRpd() > 0 && dayCount >= props.getRpd()) {
                    throw new RateLimitExceededException(
                            "Đã đạt hạn mức Gemini theo ngày (" + props.getRpd() + " request/ngày).");
                }

                // Dọn các mốc thời gian cũ hơn 60 giây
                while (!minuteWindow.isEmpty() && now - minuteWindow.peekFirst() >= WINDOW_MS) {
                    minuteWindow.pollFirst();
                }

                if (props.getRpm() <= 0 || minuteWindow.size() < props.getRpm()) {
                    minuteWindow.addLast(now);
                    dayCount++;
                    return;
                }

                // Cần chờ tới khi mốc cũ nhất rời khỏi cửa sổ
                sleepMs = WINDOW_MS - (now - minuteWindow.peekFirst()) + 15;

                if (now + sleepMs > deadline) {
                    throw new RateLimitExceededException(
                            "Hàng đợi Gemini quá tải (vượt hạn mức " + props.getRpm() + " request/phút).");
                }
            }

            try {
                Thread.sleep(Math.max(sleepMs, 15));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RateLimitExceededException("Bị gián đoạn khi chờ hạn mức Gemini.");
            }
        }
    }

    /** Số request còn lại trong ngày (ước lượng). */
    public synchronized long remainingToday() {
        long now = System.currentTimeMillis();
        if (now >= dayResetAt) return props.getRpd();
        return Math.max(0, props.getRpd() - dayCount);
    }
}
