package com.example.AI_mock_interviewer.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserResponse {
    UUID id;
    String mailAccount;
    String fullName;
    String contactEmail;
    String contactPhone;
    String avatarUrl;

    String role;

    boolean accountVerified;     // từ Users.verified
    boolean identityVerified;    // tổng hợp từ UserIdentity

    Instant createdAt;
}
