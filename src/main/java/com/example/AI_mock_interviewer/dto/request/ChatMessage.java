package com.example.AI_mock_interviewer.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChatMessage {
    private String id;           // ID tin nhắn (thường dùng UUID để tránh đụng độ)

    private MessageType type;    // CHAT, JOIN, LEAVE, TYPING (đang gõ phím)

    private String roomId;       // Định danh phòng chat hoặc channel (Ví dụ: room-123)

    private String senderId;     // ID của người gửi (Thay vì dùng tên, nên dùng ID để query DB)
    private String senderName;   // Tên người gửi (Để FE hiển thị nhanh không cần gọi thêm API)

    private String content;      // Nội dung tin nhắn

    private String fileUrl;      // (Tùy chọn) Nếu tin nhắn có đính kèm file/ảnh

    private LocalDateTime timestamp; // Thời gian gửi tin nhắn từ Server

    public enum MessageType {
        CHAT,
        JOIN,
        LEAVE
    }
}
