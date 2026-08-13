package com.example.AI_mock_interviewer.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.UUID;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuthUserProjectionResponse {
    UUID userId;
    String email;

    @JsonIgnore
    String passwordHash;
    String role;
    String fullName;
    String avatarUrl;
    Boolean mustChangePassword;

    String contactEmail;
}
