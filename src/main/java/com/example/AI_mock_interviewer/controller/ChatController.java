package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.request.ChatMessage;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

@Controller
public class ChatController {
    @MessageMapping("/chat.sendMessage") // FE gửi tin nhắn tới: /app/chat.sendMessage
    @SendTo("/topic/public") // BE xử lý xong sẽ broadcast lại tới tất cả user đang subscribe: /topic/public
    public ApiResponse<ChatMessage> sendMessage(@Payload ChatMessage chatMessage) {

        return ApiResponse.<ChatMessage>builder()
                .result(chatMessage)
                .build();
    }
}
