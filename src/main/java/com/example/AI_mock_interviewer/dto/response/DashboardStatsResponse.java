package com.example.AI_mock_interviewer.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DashboardStatsResponse {
    long completedInterviews;
    BigDecimal averageScore;
    BigDecimal bestScore;
    long questionsAnswered;
}
