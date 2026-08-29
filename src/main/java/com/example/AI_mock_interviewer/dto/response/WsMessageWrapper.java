package com.example.AI_mock_interviewer.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WsMessageWrapper<T> {
    private String type; // Loại tin nhắn, ví dụ: "ANSWER_EVALUATED"
    private T payload; // Dữ liệu thực tế của tin nhắn, có thể là bất kỳ kiểu nào
}
