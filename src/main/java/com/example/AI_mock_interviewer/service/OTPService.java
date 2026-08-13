package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.response.AuthUserProjectionResponse;
import com.example.AI_mock_interviewer.entity.OTPs;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.enums.OTPTypeEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.OTPRepository;
import com.example.AI_mock_interviewer.repository.UserIdentityRepository;
import com.example.AI_mock_interviewer.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OTPService {
    UserRepository userRepository;
    OTPRepository otpRepository;
    EmailService emailService;
    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
    UserIdentityRepository userIdentityRepository;

    // GỬI OTP
    @Transactional
    public void sendOtp(String email, Users user) {
        // Kiểm tra xem email có tồn tại trong hệ thống chưa
        AuthUserProjectionResponse authUser = userIdentityRepository.findAuthUserByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Sinh OTP 6 số
        SecureRandom random = new SecureRandom();
        String otp = String.format("%06d", random.nextInt(1_000_000));

        // Lưu hoặc cập nhật OTP vào DB (Hết hạn sau 1 phút)
        OTPs otpEntity = OTPs.builder()
                .target(authUser.getEmail()) // Giả sử email là @Id
                .code(otp)
                .expiryTime(Instant.now().plusSeconds(60))
                .type(OTPTypeEnum.VERIFY_ACCOUNT)
                .user(user)
                .isUsed(false)
                .build();

        otpRepository.deleteByTargetAndType(email, OTPTypeEnum.VERIFY_ACCOUNT);

        otpRepository.save(otpEntity);

        // Gửi email thật
        emailService.sendOtp(email, otp);
        log.info("OTP sent to {}: {}", email, otp);
    }

    // CHECK OTP
    public void verifyOtp(String email, String otpCode) {
//        OTPs savedOtp = otpRepository.findByTarget(email)
//                .orElseThrow(() -> new AppException(ErrorCode.OTP_INVALID));

        OTPs savedOtp =
                otpRepository.findTopByTargetAndTypeAndIsUsedFalseOrderByCreatedAtDesc(
                        email,
                        OTPTypeEnum.VERIFY_ACCOUNT
                )
                .orElseThrow(() -> new AppException(ErrorCode.OTP_INVALID));

        if (savedOtp.getExpiryTime().isBefore(Instant.now())) {
            throw new AppException(ErrorCode.OTP_EXPIRED);
        }

        if (!savedOtp.getCode().equals(otpCode)) {
            throw new AppException(ErrorCode.OTP_INVALID);
        }

        savedOtp.setIsUsed(true);
        otpRepository.save(savedOtp);
    }
}
