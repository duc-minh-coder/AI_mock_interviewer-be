package com.example.AI_mock_interviewer.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserProfileDetailResponse {
    String userId;
    String email;
    String role;
    String fullname;
    String avatar;
    Boolean mustChangePassword;
    String phone;
    String bio;
    String address;
    String dateOfBirth;
    Instant createdAt;
    Instant updatedAt;
    Boolean emailVerified;
    Boolean phoneVerified;
    String provider;
}

