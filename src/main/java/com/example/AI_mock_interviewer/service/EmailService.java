package com.example.AI_mock_interviewer.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailService {
    JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    @NonFinal
    String fromEmail;

    // GỬI OTP (Giữ sync để user chờ lấy mã ngay, hoặc async tùy logic FE)
    // Thường OTP cần nhanh, nhưng nếu mạng lag thì user phải chờ.
    // Tốt nhất vẫn nên Async nếu FE có countdown.
    @Async
    public void sendOtp(String toEmail, String otp) {
        try {
            sendHtmlEmail(toEmail, "Mã xác thực tài khoản",
                    "<h3>Mã xác thực của bạn là: <span style='color:red; font-size: 20px'>" + otp + "</span></h3>" +
                            "<p>Mã này có hiệu lực trong 30 giây.</p>");
        } catch (Exception e) {
            log.error("Lỗi gửi OTP đến {}: {}", toEmail, e.getMessage());
        }
    }

    // GỬI MẬT KHẨU MỚI
    @Async
    public void sendNewPassword(String toEmail, String tempPassword) {
        try {
            sendHtmlEmail(toEmail, "Cấp lại mật khẩu mới",
                    "<p>Mật khẩu tạm thời của bạn là: <b>" + tempPassword + "</b></p>" +
                            "<p>Vui lòng đăng nhập và đổi mật khẩu ngay.</p>");
        } catch (Exception e) {
            log.error("Lỗi gửi pass mới đến {}: {}", toEmail, e.getMessage());
        }
    }

    // GỬI THÔNG BÁO HỆ THỐNG (Dùng cho OrderService)
    // OrderService sẽ chạy tiếp mà không bị delay 3-5s.
    @Async
    public void sendNotificationToEmail(String toEmail, String subject, String contentHtml) {
        try {
            sendHtmlEmail(toEmail, subject, contentHtml);
        } catch (Exception e) {
            // Log lỗi thôi, không throw exception để tránh ảnh hưởng luồng chính
            log.error("Failed to send notification email to {}", toEmail, e);
        }
    }

    @Async
    public void sendNotificationToEmail(String toEmail, String text) {
        try {
            sendHtmlEmail(toEmail, "Thông báo hệ thống", "<p>" + text + "</p>");
        } catch (Exception e) {
            log.error("Failed to send simple email to {}", toEmail, e);
        }
    }

    private void sendHtmlEmail(String to, String subject, String htmlBody) throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = javaMailSender.createMimeMessage();
        MimeMessageHelper helper =
                new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());

        helper.setFrom(fromEmail, fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true); // true = bật chế độ HTML

        javaMailSender.send(message);
        log.info("Email sent successfully to: {}", to);
    }
}
