package com.example.AI_mock_interviewer.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Table(name = "answers",
        indexes = {
                @Index(name = "idx_answers_question_id", columnList = "question_id")
        }
)
public class Answers {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false, unique = true)
    InterviewQuestions question;

    @Column(name = "answer_text", nullable = false, columnDefinition = "TEXT")
    String answerText;

    @Column(name = "score", precision = 4, scale = 2)
    BigDecimal score;

    @Column(name = "feedback", columnDefinition = "TEXT")
    String feedback;

    @Column(name = "strengths", columnDefinition = "TEXT")
    String strengths;

    @Column(name = "weaknesses", columnDefinition = "TEXT")
    String weaknesses;

    @Column(name = "model_answer", columnDefinition = "TEXT")
    String modelAnswer;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, columnDefinition = "timestamptz")
    Instant createdAt;
}
