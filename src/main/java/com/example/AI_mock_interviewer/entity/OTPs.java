package com.example.AI_mock_interviewer.entity;

import com.example.AI_mock_interviewer.enums.OTPTypeEnum;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OTPs {
    @Id
    @GeneratedValue
    UUID id;

    @Column(nullable = false, length = 10)
    String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    Users user;

    // Target — nơi gửi/áp dụng mã, có thể là email, phone, hoặc provider_user_id tùy context
    @Column(name = "target", length = 255)
    String target;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    OTPTypeEnum type;

    @Column(nullable = false)
    Instant expiryTime;

    @Column(name = "is_used", nullable = false)
    @Builder.Default
    Boolean isUsed = false;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    Instant createdAt = Instant.now();
}
