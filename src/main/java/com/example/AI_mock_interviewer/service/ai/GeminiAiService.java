package com.example.AI_mock_interviewer.service.ai;

import com.example.AI_mock_interviewer.configuration.GeminiProperties;
import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import com.example.AI_mock_interviewer.enums.QuestionTypeEnum;
import com.example.AI_mock_interviewer.service.ai.dto.AnswerEvaluation;
import com.example.AI_mock_interviewer.service.ai.dto.GeneratedQuestion;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cài đặt {@link AiService} dùng Google Gemini (REST generateContent).
 * Khi chưa cấu hình GEMINI_API_KEY, tự động dùng fallback nội bộ để hệ thống vẫn chạy được
 * (sinh câu hỏi mẫu và chấm điểm dựa trên heuristic) — hữu ích cho môi trường dev/demo.
 */
@Slf4j
@Service
public class GeminiAiService implements AiService {

    private final GeminiProperties props;
    private final ObjectMapper objectMapper;
    private final GeminiRateLimiter rateLimiter;
    private final WebClient webClient;

    public GeminiAiService(GeminiProperties props, ObjectMapper objectMapper, GeminiRateLimiter rateLimiter) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.rateLimiter = rateLimiter;
        this.webClient = WebClient.builder()
                .baseUrl(props.getBaseUrl())
                .codecs(c -> c.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
        if (props.isEnabled()) {
            log.info("GeminiAiService: đã bật (model={}, {} RPM / {} RPD)",
                    props.getModel(), props.getRpm(), props.getRpd());
        } else {
            log.warn("GeminiAiService: chưa có GEMINI_API_KEY -> dùng FALLBACK nội bộ.");
        }
    }

    // ==================== SINH CÂU HỎI ====================
    @Override
    public List<GeneratedQuestion> generateQuestions(
            String position, DifficultyEnum difficulty, InterviewTypeEnum type,
            int count, String resumeText, String jdText) {

        if (!props.isEnabled()) {
            return fallbackQuestions(position, difficulty, type, count);
        }

        String prompt = buildQuestionPrompt(position, difficulty, type, count, resumeText, jdText);
        try {
            String json = callGemini(prompt, 0.9);
            JsonNode root = objectMapper.readTree(json);
            JsonNode arr = root.has("questions") ? root.get("questions") : root;

            List<GeneratedQuestion> result = new ArrayList<>();
            if (arr != null && arr.isArray()) {
                for (JsonNode node : arr) {
                    String text = node.path("questionText").asText("").trim();
                    if (text.isEmpty()) continue;
                    result.add(GeneratedQuestion.builder()
                            .questionText(text)
                            .questionType(parseQuestionType(node.path("questionType").asText(null), type))
                            .difficulty(parseDifficulty(node.path("difficulty").asText(null), difficulty))
                            .build());
                }
            }
            if (result.isEmpty()) {
                log.warn("Gemini trả về rỗng khi sinh câu hỏi -> fallback.");
                return fallbackQuestions(position, difficulty, type, count);
            }
            // Cắt/bù cho đủ số lượng yêu cầu
            if (result.size() > count) return new ArrayList<>(result.subList(0, count));
            return result;
        } catch (Exception e) {
            log.error("Lỗi gọi Gemini sinh câu hỏi -> fallback. {}", e.getMessage());
            return fallbackQuestions(position, difficulty, type, count);
        }
    }

    // ==================== SINH CÂU HỎI ĐỘNG (FOLLOW-UP) ====================
    @Override
    public GeneratedQuestion generateNextQuestion(String position, DifficultyEnum difficulty,
                                                  InterviewTypeEnum type, String previousQuestionText,
                                                  String previousAnswerText) {
        if (!props.isEnabled()) {
            return fallbackQuestions(position, difficulty, type, 1).get(0);
        }

        // Tạo Prompt yêu cầu JSON nghiêm ngặt
        String prompt = "Bạn là người phỏng vấn kỹ thuật cho vị trí \"" + position + "\".\n" +
                "Câu hỏi trước đó của bạn là: \"" + previousQuestionText + "\"\n" +
                "Ứng viên vừa trả lời: \"" + truncate(previousAnswerText, 2000) + "\"\n\n" +
                "Nhiệm vụ: Dựa vào câu trả lời trên, hãy tạo ra 1 câu hỏi tiếp theo (Độ khó: " + difficulty + ", Loại: " + type + "). " +
                "Nếu ứng viên trả lời thiếu, hãy hỏi sâu thêm (follow-up). Nếu đã tốt, hãy chuyển sang khía cạnh khác của kỹ năng.\n\n" +
                "CHỈ TRẢ VỀ JSON HỢP LỆ VỚI CẤU TRÚC SAU (không giải thích thêm):\n" +
                "{\"questionText\":\"nội dung câu hỏi\",\"questionType\":\"SHORT_ANSWER|CODING|OPEN_ENDED\",\"difficulty\":\"EASY|MEDIUM|HARD\"}";

        try {
            String json = callGemini(prompt, 0.8);
            JsonNode node = objectMapper.readTree(json);

            // Xử lý trường hợp AI bọc trong mảng hoặc trả trực tiếp object
            if (node.isArray() && node.size() > 0) node = node.get(0);

            return GeneratedQuestion.builder()
                    .questionText(node.path("questionText").asText("").trim())
                    .questionType(parseQuestionType(node.path("questionType").asText(null), type))
                    .difficulty(parseDifficulty(node.path("difficulty").asText(null), difficulty))
                    .build();

        } catch (Exception e) {
            log.error("Lỗi gọi Gemini sinh câu hỏi động -> dùng fallback. Lỗi: {}", e.getMessage());
            return fallbackQuestions(position, difficulty, type, 1).get(0);
        }
    }

    // ==================== CHẤM ĐIỂM ====================
    @Override
    public AnswerEvaluation evaluateAnswer(
            String position, String questionText, String answerText, DifficultyEnum difficulty) {

        if (!props.isEnabled()) {
            return fallbackEvaluation(answerText);
        }

        String prompt = buildEvaluationPrompt(position, questionText, answerText, difficulty);
        try {
            String json = callGemini(prompt, 0.3);
            JsonNode node = objectMapper.readTree(json);
            // Một số model bọc trong mảng
            if (node.isArray() && node.size() > 0) node = node.get(0);

            BigDecimal score = clampScore(node.path("score").asDouble(0));
            return AnswerEvaluation.builder()
                    .score(score)
                    .feedback(node.path("feedback").asText("").trim())
                    .strengths(node.path("strengths").asText("").trim())
                    .weaknesses(node.path("weaknesses").asText("").trim())
                    .modelAnswer(node.path("modelAnswer").asText("").trim())
                    .build();
        } catch (Exception e) {
            log.error("Lỗi gọi Gemini chấm điểm -> fallback. {}", e.getMessage());
            return fallbackEvaluation(answerText);
        }
    }

    // ==================== GỌI GEMINI ====================
    private String callGemini(String prompt, double temperature) {
        // Chặn theo hạn mức RPM/RPD trước khi gọi (ném RateLimitExceededException nếu quá tải)
        rateLimiter.acquire();

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of(
                        "parts", List.of(Map.of("text", prompt))
                )),
                "generationConfig", Map.of(
                        "temperature", temperature,
                        "responseMimeType", "application/json"
                )
        );

        JsonNode response = webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/models/{model}:generateContent")
                        .queryParam("key", props.getApiKey())
                        .build(props.getModel()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .retryWhen(Retry.backoff(Math.max(props.getMaxRetries(), 0), Duration.ofSeconds(2))
                        .maxBackoff(Duration.ofSeconds(20))
                        .filter(this::isRetriable))
                .timeout(Duration.ofSeconds(90))
                .block();

        if (response == null) {
            throw new IllegalStateException("Gemini trả về null");
        }
        // candidates[0].content.parts[0].text
        JsonNode textNode = response
                .path("candidates").path(0)
                .path("content").path("parts").path(0)
                .path("text");
        if (textNode.isMissingNode() || textNode.asText().isBlank()) {
            throw new IllegalStateException("Gemini không có nội dung: " + response.toString());
        }
        return textNode.asText();
    }

    // ==================== PROMPT ====================
    private String buildQuestionPrompt(String position, DifficultyEnum difficulty,
                                       InterviewTypeEnum type, int count,
                                       String resumeText, String jdText) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bạn là một người phỏng vấn kỹ thuật giàu kinh nghiệm cho vị trí ").append(position).append(" (Intern/Fresher).\n");
        sb.append("Hãy tạo đúng ").append(count).append(" câu hỏi phỏng vấn bằng TIẾNG VIỆT cho vị trí/chủ đề: \"")
                .append(position).append("\".\n");
        sb.append("Loại phỏng vấn: ").append(type).append(". Độ khó: ").append(difficulty).append(".\n");
        if (resumeText != null && !resumeText.isBlank()) {
            sb.append("\n--- CV ỨNG VIÊN ---\n").append(truncate(resumeText, 4000)).append("\n");
            sb.append("Hãy bám sát kinh nghiệm/kỹ năng trong CV để hỏi.\n");
        }
        if (jdText != null && !jdText.isBlank()) {
            sb.append("\n--- MÔ TẢ CÔNG VIỆC (JD) ---\n").append(truncate(jdText, 4000)).append("\n");
            sb.append("Hãy bám sát yêu cầu trong JD để hỏi.\n");
        }
        sb.append("\nYêu cầu định dạng: CHỈ trả về JSON hợp lệ, không giải thích thêm, theo cấu trúc:\n");
        sb.append("{\"questions\":[{\"questionText\":\"...\",\"questionType\":\"SHORT_ANSWER|CODING|OPEN_ENDED|MULTIPLE_CHOICE\",\"difficulty\":\"EASY|MEDIUM|HARD\"}]}\n");
        sb.append("Câu hỏi phải rõ ràng, sát thực tế, tăng dần độ khó, tránh trùng lặp.");
        return sb.toString();
    }

    private String buildEvaluationPrompt(String position, String questionText,
                                         String answerText, DifficultyEnum difficulty) {
        return "Bạn là giám khảo phỏng vấn kỹ thuật cho vị trí \"" + position + "\".\n" +
                "Hãy chấm điểm câu trả lời của ứng viên một cách khách quan.\n\n" +
                "CÂU HỎI (độ khó " + difficulty + "): " + questionText + "\n\n" +
                "CÂU TRẢ LỜI CỦA ỨNG VIÊN: " + truncate(answerText, 4000) + "\n\n" +
                "Hãy đánh giá bằng TIẾNG VIỆT. CHỈ trả về JSON hợp lệ theo cấu trúc:\n" +
                "{\"score\": <số thực 0-10>, \"feedback\":\"nhận xét tổng quan\", " +
                "\"strengths\":\"điểm mạnh\", \"weaknesses\":\"điểm cần cải thiện\", " +
                "\"modelAnswer\":\"gợi ý câu trả lời mẫu ngắn gọn\"}\n" +
                "Chấm điểm nghiêm túc: câu trả lời trống hoặc sai hoàn toàn = 0-2, " +
                "đúng một phần = 3-6, tốt = 7-8, xuất sắc = 9-10.";
    }

    // ==================== FALLBACK ====================
    private List<GeneratedQuestion> fallbackQuestions(String position, DifficultyEnum difficulty,
                                                      InterviewTypeEnum type, int count) {
        String[] templates = {
                "Giới thiệu ngắn gọn về bản thân và kinh nghiệm của bạn liên quan đến %s.",
                "Bạn hiểu thế nào về các khái niệm cốt lõi trong %s?",
                "Hãy nêu một thử thách kỹ thuật bạn từng gặp khi làm việc với %s và cách bạn giải quyết.",
                "Sự khác nhau giữa các khái niệm quan trọng trong %s là gì?",
                "Làm thế nào để tối ưu hiệu năng trong một hệ thống liên quan đến %s?",
                "Bạn xử lý lỗi và ngoại lệ như thế nào trong %s?",
                "Giải thích cách bạn thiết kế / tổ chức code cho một dự án %s.",
                "Các nguyên tắc bảo mật cần lưu ý khi làm việc với %s là gì?",
                "Bạn kiểm thử (testing) như thế nào cho phần liên quan đến %s?",
                "Theo bạn, best practice quan trọng nhất khi làm việc với %s là gì? Vì sao?"
        };
        List<GeneratedQuestion> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String q = String.format(templates[i % templates.length], position);
            if (i >= templates.length) q = "(Câu " + (i + 1) + ") " + q;
            list.add(GeneratedQuestion.builder()
                    .questionText(q)
                    .questionType(defaultTypeFor(type))
                    .difficulty(difficulty)
                    .build());
        }
        return list;
    }

    private AnswerEvaluation fallbackEvaluation(String answerText) {
        String a = answerText == null ? "" : answerText.trim();
        int len = a.length();
        double base;
        if (len < 25) base = 3;
        else if (len < 80) base = 5;
        else if (len < 200) base = 7;
        else base = 8;
        BigDecimal score = clampScore(base);
        String feedback = len < 25
                ? "Câu trả lời còn quá ngắn, chưa thể hiện đủ hiểu biết. Hãy trình bày chi tiết hơn kèm ví dụ."
                : "Câu trả lời có ý đúng. Hãy bổ sung ví dụ cụ thể và giải thích sâu hơn để thuyết phục hơn.";
        return AnswerEvaluation.builder()
                .score(score)
                .feedback(feedback)
                .strengths(len >= 80 ? "Có trình bày, diễn đạt tương đối rõ ràng." : "Đã trả lời đúng trọng tâm câu hỏi.")
                .weaknesses("Cần thêm chiều sâu kỹ thuật, ví dụ minh hoạ và cấu trúc trình bày mạch lạc.")
                .modelAnswer("(Chế độ demo — chưa cấu hình GEMINI_API_KEY nên chưa có câu trả lời mẫu chi tiết.)")
                .build();
    }

    // ==================== HELPERS ====================
    /** Retry khi bị giới hạn tốc độ (429) hoặc lỗi tạm thời phía Gemini (5xx). */
    private boolean isRetriable(Throwable t) {
        if (t instanceof WebClientResponseException ex) {
            int code = ex.getStatusCode().value();
            return code == 429 || code >= 500;
        }
        return false;
    }

    private QuestionTypeEnum defaultTypeFor(InterviewTypeEnum type) {
        if (type == InterviewTypeEnum.CODING) return QuestionTypeEnum.CODING;
        return QuestionTypeEnum.OPEN_ENDED;
    }

    private QuestionTypeEnum parseQuestionType(String raw, InterviewTypeEnum fallbackType) {
        if (raw != null) {
            try {
                return QuestionTypeEnum.valueOf(raw.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        return defaultTypeFor(fallbackType);
    }

    private DifficultyEnum parseDifficulty(String raw, DifficultyEnum fallback) {
        if (raw != null) {
            try {
                return DifficultyEnum.valueOf(raw.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        return fallback;
    }

    private BigDecimal clampScore(double v) {
        if (v < 0) v = 0;
        if (v > 10) v = 10;
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
