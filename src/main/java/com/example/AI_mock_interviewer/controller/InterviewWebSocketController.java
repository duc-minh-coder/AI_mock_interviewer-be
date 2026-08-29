package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.request.SubmitAnswerRequest;
import com.example.AI_mock_interviewer.service.InterviewService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Slf4j
@Controller // Chú ý: @Controller chứ không phải @RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InterviewWebSocketController {
    InterviewService interviewService;

    @MessageMapping("/interview.submitAnswer") // Client sẽ gửi tin nhắn lên endpoint này
//    @SendTo("/topic/room/{roomId}") // dùng để gửi đến 1 nhóm phòng - messageMapping cg phải có roomId
    public void submitAnswer(SubmitAnswerRequest request) {
        log.info("Submitting answer for question: {}", request.getQuestionId());

        interviewService.submitAnswerAndGetNextQuestion(
                request.getSessionId(),
                request.getQuestionId(),
                request.getAnswerText()
        );
    }
}
