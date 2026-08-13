package com.example.AI_mock_interviewer.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateJobDescriptionRequest {
    String title;
    String companyName;
    String content;
}
