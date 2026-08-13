package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.response.SubmitAnswerResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Mock AI Service - Returns mock data for interview evaluation
 * TODO: Replace with actual AI service (OpenAI, Claude, etc.)
 */
@Service
@Slf4j
public class MockAIService {

    private static final Random random = new Random();

    private static final List<String> MOCK_QUESTIONS = Arrays.asList(
            "Bạn sử dụng Redis như thế nào trong các dự án của bạn?",
            "Hãy giải thích về transaction trong PostgreSQL?",
            "Spring Boot autoconfiguration hoạt động như thế nào?",
            "Làm thế nào để optimize performance của một application?",
            "Bạn xử lý lỗi exception như thế nào?",
            "Hãy nói về design pattern mà bạn sử dụng nhiều nhất?",
            "Làm thế nào để ensure database consistency?",
            "Hãy giải thích về concurrency control?",
            "Bạn test code như thế nào?",
            "Hãy nói về CI/CD pipeline mà bạn sử dụng?"
    );

    private static final List<String> MOCK_STRENGTHS = Arrays.asList(
            "Giải thích rõ ràng và chi tiết",
            "Có kiến thức thực tế về công nghệ",
            "Trả lời đúng trọng tâm của câu hỏi",
            "Sử dụng ví dụ cụ thể",
            "Hiểu sâu về khái niệm"
    );

    private static final List<String> MOCK_WEAKNESSES = Arrays.asList(
            "Có thể chi tiết hơn về best practices",
            "Nên cung cấp ví dụ code cụ thể",
            "Có thể nhắc đến trade-offs của giải pháp",
            "Nên thảo luận về performance impact",
            "Có thể nói về scaling considerations"
    );

    private static final List<String> MOCK_MODEL_ANSWERS = Arrays.asList(
            "Redis được sử dụng chủ yếu cho caching data, session storage, và message queue. Điểm mạnh là tốc độ truy cập nhanh, nhưng cần xử lý cache invalidation cẩn thận.",
            "PostgreSQL transaction được implement dựa trên ACID properties. Sử dụng MVCC (Multi-Version Concurrency Control) để tối ưu concurrency.",
            "Spring Boot autoconfiguration sử dụng @Conditional annotations để tự động inject beans dựa trên classpath và properties.",
            "Performance optimization bao gồm database indexing, caching, async processing, connection pooling, và code profiling.",
            "Exception handling nên sử dụng try-catch cho specific exceptions, log đầy đủ, và return meaningful error messages.",
            "Các design patterns phổ biến: Singleton, Factory, Strategy, Decorator, Observer, và Dependency Injection.",
            "Database consistency được ensure thông qua transactions, constraints, và careful state management.",
            "Concurrency control sử dụng locks, optimistic locking (version columns), và MVCC để avoid conflicts.",
            "Testing nên cover unit tests, integration tests, và end-to-end tests với tối thiểu 70% code coverage.",
            "CI/CD pipeline thường bao gồm: SCM → Build → Test → Deploy to Staging → Deploy to Production."
    );

    /**
     * Generate first question based on resume, job description, và difficulty
     */
    public String generateFirstQuestion(String resumeContent, String jobDescriptionContent, String difficulty) {
        log.info("Generating first question for difficulty: {}", difficulty);
        return "Dựa trên CV của bạn, tôi thấy bạn có kinh nghiệm với Spring Boot. Hãy cho tôi biết về thư viện hoặc framework yêu thích nhất của bạn và tại sao?";
    }

    /**
     * Evaluate answer and generate feedback
     */
    public SubmitAnswerResponse evaluateAnswer(String questionText, String answerText, String difficulty) {
        log.info("Evaluating answer for question: {}", questionText);

        // Mock scoring based on answer length and difficulty
        BigDecimal score = calculateMockScore(answerText, difficulty);

        // Generate mock feedback
        String feedback = generateMockFeedback(score);

        // Select random strengths and weaknesses
        List<String> strengths = getRandomItems(MOCK_STRENGTHS, 2);
        List<String> weaknesses = getRandomItems(MOCK_WEAKNESSES, 2);

        // Select random model answer
        String modelAnswer = MOCK_MODEL_ANSWERS.get(random.nextInt(MOCK_MODEL_ANSWERS.size()));

        // Generate next question
        String nextQuestion = getRandomItems(MOCK_QUESTIONS, 1).get(0);

        return SubmitAnswerResponse.builder()
                .score(score)
                .feedback(feedback)
                .strengths(strengths)
                .weaknesses(weaknesses)
                .modelAnswer(modelAnswer)
                .nextQuestion(nextQuestion)
                .build();
    }

    /**
     * Calculate mock score based on answer length
     */
    private BigDecimal calculateMockScore(String answerText, String difficulty) {
        int length = answerText.length();
        double baseScore = 5.0;

        if (length < 50) {
            baseScore = 4.0;
        } else if (length < 100) {
            baseScore = 5.5;
        } else if (length < 200) {
            baseScore = 6.5;
        } else if (length < 300) {
            baseScore = 7.5;
        } else {
            baseScore = 8.0 + (random.nextDouble() * 2); // 8.0 - 10.0
        }

        // Add randomness
        baseScore += (random.nextDouble() - 0.5) * 0.5;
        baseScore = Math.max(1.0, Math.min(10.0, baseScore));

        return new BigDecimal(String.format("%.2f", baseScore));
    }

    /**
     * Generate mock feedback based on score
     */
    private String generateMockFeedback(BigDecimal score) {
        double scoreValue = score.doubleValue();

        if (scoreValue >= 8.5) {
            return "Rất tốt! Bạn có hiểu biết sâu sắc và trả lời rất chi tiết. Hãy tiếp tục duy trì phong độ này.";
        } else if (scoreValue >= 7.0) {
            return "Tốt! Bạn hiểu được vấn đề nhưng có thể cung cấp thêm chi tiết hoặc ví dụ cụ thể.";
        } else if (scoreValue >= 5.5) {
            return "Khá. Bạn có kiến thức cơ bản nhưng nên tìm hiểu sâu hơn về các khía cạnh khác.";
        } else {
            return "Bạn nên cải thiện. Hãy nghiên cứu thêm về chủ đề này để có câu trả lời toàn diện hơn.";
        }
    }

    /**
     * Get random items from a list
     */
    private <T> List<T> getRandomItems(List<T> list, int count) {
        return list.stream()
                .skip(random.nextInt(list.size()))
                .limit(count)
                .toList();
    }

    /**
     * Calculate overall score from all answers
     */
    public String calculateOverallFeedback(double averageScore) {
        if (averageScore >= 8.5) {
            return "Xuất sắc! Bạn đã thể hiện kiến thức sâu rộng và kỹ năng rất tốt. Bạn sẽ là một ứng viên mạnh mẽ cho vị trí này.";
        } else if (averageScore >= 7.0) {
            return "Tốt! Bạn có kiến thức vững chắc. Để cải thiện hơn nữa, hãy tập trung vào các lĩnh vực còn yếu.";
        } else if (averageScore >= 5.5) {
            return "Khá. Bạn có năng lực cơ bản nhưng cần cải thiện thêm ở một số lĩnh vực.";
        } else {
            return "Bạn cần cải thiện thêm. Hãy tập trung học hỏi thêm kiến thức và kỹ năng kỹ thuật.";
        }
    }
}
