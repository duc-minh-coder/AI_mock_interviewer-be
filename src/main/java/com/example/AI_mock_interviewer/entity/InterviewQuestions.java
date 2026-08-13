package com.example.AI_mock_interviewer.entity;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.QuestionTypeEnum;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Table(name = "interview_questions",
        indexes = {
                @Index(name = "idx_interview_questions_session_id", columnList = "session_id"),
                @Index(name = "idx_interview_questions_parent_id", columnList = "parent_question_id")
        }
)
public class InterviewQuestions {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    InterviewSessions session;

    @Column(name = "question_number", nullable = false)
    Integer questionNumber;

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    String questionText;

    @Column(name = "question_type")
    @Enumerated(EnumType.STRING)
    QuestionTypeEnum questionType;

    @Column(name = "difficulty")
    @Enumerated(EnumType.STRING)
    DifficultyEnum difficulty;

    @Column(name = "is_follow_up")
    @Builder.Default
    Boolean isFollowUp = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_question_id")
    InterviewQuestions parentQuestion;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, columnDefinition = "timestamptz")
    Instant createdAt;

    // Relationship with child questions (follow-ups)
    @OneToMany(mappedBy = "parentQuestion", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    List<InterviewQuestions> followUpQuestions = new ArrayList<>();

    // Relationship with Answer
    @OneToOne(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    Answers answer;
}
