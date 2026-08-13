package com.example.AI_mock_interviewer.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class JobDescriptionResponse {
    Long id;
    String title;
    String companyName;
    String content;
    Instant createdAt;
    Instant updatedAt;
}
