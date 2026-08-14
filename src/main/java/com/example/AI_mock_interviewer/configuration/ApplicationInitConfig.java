package com.example.AI_mock_interviewer.configuration;

import com.example.AI_mock_interviewer.entity.Roles;
import com.example.AI_mock_interviewer.entity.UserIdentity;
import com.example.AI_mock_interviewer.entity.Users;
import com.example.AI_mock_interviewer.enums.IdentityProviderEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.RoleRepository;
import com.example.AI_mock_interviewer.repository.UserIdentityRepository;
import com.example.AI_mock_interviewer.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.UUID;

/**
 * Khởi tạo dữ liệu nền cho ứng dụng AI Mock Interviewer:
 * - Tạo sẵn các Role (USER, ADMIN)
 * - Tạo tài khoản Admin đầu tiên nếu chưa tồn tại
 *
 * Toàn bộ code liên quan tới e-commerce (ví, ngân hàng, shop, seller, category)
 * của dự án cũ đã được loại bỏ vì không thuộc phạm vi ứng dụng này.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ApplicationInitConfig {
    PasswordEncoder passwordEncoder;
    UserIdentityRepository userIdentityRepository;
    UserRepository userRepository;
    RoleRepository roleRepository;

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER = "USER";

    @Bean
    @ConditionalOnProperty(prefix = "spring.datasource", value = "driver-class-name", havingValue = "org.postgresql.Driver")
    ApplicationRunner applicationRunner(
            @Value("${app.init-admin.email:admin@webluyenpv.com}") String adminEmail,
            @Value("${app.init-admin.password:admin123}") String rawPassword
    ) {
        return args -> {
            // 1. Khởi tạo các Role cơ bản
            createRoleIfNotExists(ROLE_ADMIN);
            createRoleIfNotExists(ROLE_USER);

            Roles adminRole = roleRepository.findByCode(ROLE_ADMIN)
                    .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

            // 2. Tạo tài khoản Admin nếu chưa có
            if (userIdentityRepository.existsByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, adminEmail)) {
                log.info("Admin account already exists: {}", adminEmail);
                return;
            }

            String password = (rawPassword == null || rawPassword.isBlank())
                    ? UUID.randomUUID().toString()
                    : rawPassword;

            if (rawPassword == null || rawPassword.isBlank()) {
                log.warn("ADMIN PASSWORD GENERATED: {}", password);
            }

            Users adminUser = Users.builder()
                    .fullName("System Administrator")
                    .contactEmail(adminEmail)
                    .userRole(adminRole)
                    .verified(true)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();
            adminUser = userRepository.save(adminUser);

            UserIdentity adminIdentity = UserIdentity.builder()
                    .user(adminUser)
                    .provider(IdentityProviderEnum.LOCAL)
                    .providerUserId(adminEmail)
                    .email(adminEmail)
                    .passwordHash(passwordEncoder.encode(password))
                    .verified(true)
                    .mustChangePassword(false)
                    .createdAt(Instant.now())
                    .build();
            userIdentityRepository.save(adminIdentity);

            log.info("Admin account created: {}", adminEmail);
        };
    }

    private void createRoleIfNotExists(String roleCode) {
        if (!roleRepository.existsByCode(roleCode)) {
            roleRepository.save(Roles.builder().code(roleCode).build());
        }
    }
}
