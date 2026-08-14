package com.example.AI_mock_interviewer.entity;

import com.example.AI_mock_interviewer.enums.DifficultyEnum;
import com.example.AI_mock_interviewer.enums.InterviewSessionStatusEnum;
import com.example.AI_mock_interviewer.enums.InterviewTypeEnum;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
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
@Table(name = "interview_sessions",
        indexes = {
                @Index(name = "idx_interview_sessions_user_id", columnList = "user_id"),
                @Index(name = "idx_interview_sessions_resume_id", columnList = "resume_id"),
                @Index(name = "idx_interview_sessions_job_description_id", columnList = "job_description_id"),
                @Index(name = "idx_interview_sessions_status", columnList = "status")
        }
)
public class InterviewSessions {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    Users user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
    Resumes resume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_description_id")
    JobDescriptions jobDescription;

    @Column(name = "position", nullable = false, length = 150)
    String position;

    @Column(name = "difficulty", nullable = false)
    @Enumerated(EnumType.STRING)
    DifficultyEnum difficulty;

    @Column(name = "interview_type", nullable = false)
    @Enumerated(EnumType.STRING)
    InterviewTypeEnum interviewType;

    @Column(name = "total_questions", nullable = false)
    Integer totalQuestions;

    @Column(name = "answered_questions")
    @Builder.Default
    Integer answeredQuestions = 0;

    @Column(name = "total_score", precision = 4, scale = 2)
    BigDecimal totalScore;

    @Column(name = "job_title", length = 200)
    String jobTitle;

    @Column(name = "overall_feedback", columnDefinition = "TEXT")
    String overallFeedback;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    InterviewSessionStatusEnum status;

    @Column(name = "started_at", columnDefinition = "timestamptz")
    Instant startedAt;

    @Column(name = "completed_at", columnDefinition = "timestamptz")
    Instant completedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, columnDefinition = "timestamptz")
    Instant createdAt;

    // Relationship with InterviewQuestions
    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    List<InterviewQuestions> questions = new ArrayList<>();
}
