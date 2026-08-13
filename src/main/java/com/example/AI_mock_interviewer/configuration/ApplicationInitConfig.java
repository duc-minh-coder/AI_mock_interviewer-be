package com.example.AI_mock_interviewer.configuration;

import com.example.AI_mock_interviewer.entity.*;
import com.example.AI_mock_interviewer.enums.*;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.*;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ApplicationInitConfig {
    PasswordEncoder passwordEncoder;
    UserIdentityRepository userIdentityRepository;
    UserRepository userRepository;
    RoleRepository roleRepository;

//    private static final String SYSTEM_FINANCE_EMAIL = "system.revenue@local";

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER = "USER";
    private static final String ROLE_SELLER = "SELLER";

    @Bean
    @ConditionalOnProperty(prefix = "spring.datasource", value = "driver-class-name", havingValue = "org.postgresql.Driver")
    ApplicationRunner applicationRunner(
            @Value("${app.init-admin.email}") String adminEmail,
            @Value("${app.init-admin.password:}") String rawPassword
    ) {
        return args -> {
            // Init Roles
            createRoleIfNotExists(ROLE_ADMIN);
            createRoleIfNotExists(ROLE_USER);
            createRoleIfNotExists(ROLE_SELLER);

            Roles adminRole = roleRepository.findByCode(ROLE_ADMIN)
                    .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

            Users adminUser;

            // Kiểm tra Admin
            if (userIdentityRepository.existsByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, adminEmail)) {
                log.info("Admin account already exists.");
                // Phải tìm User ra để dùng cho việc tạo ví bên dưới
                adminUser = userRepository.findByContactEmail(adminEmail)
                        .orElseThrow(() -> new RuntimeException("Admin Identity exists but User entity missing!"));
            } else {
                // Tạo mới Admin
                String password = (rawPassword == null || rawPassword.isBlank())
                        ? UUID.randomUUID() + UUID.randomUUID().toString()
                        : rawPassword;

                if (rawPassword == null || rawPassword.isBlank()) {
                    log.warn("ADMIN PASSWORD GENERATED: {}", password);
                }

                adminUser = Users.builder()
                        .fullName("System Administrator")
                        .contactEmail(adminEmail)
                        .userRole(adminRole)
                        .verified(true)
                        .createdAt(Instant.now())
                        .build();
                adminUser = userRepository.save(adminUser);

                UserIdentity adminIdentity = UserIdentity.builder()
                        .user(adminUser)
                        .provider(IdentityProviderEnum.LOCAL)
                        .providerUserId(adminEmail)
                        .email(adminEmail)
                        .passwordHash(passwordEncoder.encode(password))
                        .verified(true)
                        .mustChangePassword(true)
                        .build();
                userIdentityRepository.save(adminIdentity);
                log.info("Admin account created.");
            }
        };
    }

    private void createRoleIfNotExists(String roleCode) {
        if (!roleRepository.existsByCode(roleCode)) {
            roleRepository.save(Roles.builder().code(roleCode).build());
        }
    }

}
