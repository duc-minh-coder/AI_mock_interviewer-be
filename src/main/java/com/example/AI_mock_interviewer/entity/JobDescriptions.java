package com.example.AI_mock_interviewer.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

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
@Table(name = "job_descriptions",
        indexes = {
                @Index(name = "idx_job_descriptions_user_id", columnList = "user_id")
        }
)
public class JobDescriptions {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    Users user;

    @Column(name = "title", nullable = false, length = 200)
    String title;

    @Column(name = "company_name", length = 200)
    String companyName;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    String content;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, columnDefinition = "timestamptz")
    Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    Instant updatedAt;

    // Relationship with InterviewSessions
    @OneToMany(mappedBy = "jobDescription", cascade = CascadeType.ALL, orphanRemoval = false)
    @JsonIgnore
    List<InterviewSessions> interviewSessions = new ArrayList<>();
}
