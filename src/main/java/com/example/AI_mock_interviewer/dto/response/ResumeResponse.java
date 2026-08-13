package com.example.AI_mock_interviewer.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ResumeResponse {
    Long id;
    String fileName;
    String fileUrl;
    String parsedContent;
    Instant createdAt;
    Instant updatedAt;
}
