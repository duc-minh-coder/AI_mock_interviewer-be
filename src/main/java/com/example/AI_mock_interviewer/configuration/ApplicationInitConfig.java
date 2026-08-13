package com.example.AI_mock_interviewer.configuration;

import com.example.AI_mock_interviewer.entity.*;
import com.example.AI_mock_interviewer.enums.*;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.*;
import com.example.AI_mock_interviewer.service.BankService;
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
    WalletRepository walletRepository;
    BankRepository bankRepository;
    CategoryRepository categoryRepository;
    SellerProfileRepository sellerProfileRepository;
    ShopMemberRepository shopMemberRepository;
    ShopProfileRepository shopProfileRepository;

    @Value("${app.payment.admin-wallet-usd-id}")
    @NonFinal
    String adminWalletUsdId;

    @Value("${app.payment.admin-wallet-vnd-id}")
    @NonFinal
    String adminWalletVndId;

//    private static final String SYSTEM_FINANCE_EMAIL = "system.revenue@local";

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER = "USER";
    private static final String ROLE_SELLER = "SELLER";

    @Bean
    @ConditionalOnProperty(prefix = "spring.datasource", value = "driver-class-name", havingValue = "org.postgresql.Driver")
    ApplicationRunner applicationRunner(
            @Value("${app.init-admin.email}") String adminEmail,
            @Value("${app.init-admin.password:}") String rawPassword,
            @Value("${app.init-admin.system-email}") String systemEmail,
            @Value("${app.init-admin.system-password:}") String systemPassword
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
                        .status(UserStatusEnum.ACTIVE)
                        .createdAt(Instant.now())
                        .referralCode("ADM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase())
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

            createSystemSellerProfileIfNotExists(adminUser);

            // Tạo "ADMIN ẢO" (Chỉ để xem tiền thu được)
            Users systemFinanceUser = createSystemFinanceUser(systemEmail, systemPassword);

            // TẠO 2 VÍ HỆ THỐNG (VND & USD)
            createSystemWalletIfNotExists(systemFinanceUser, UUID.fromString(adminWalletVndId), "VND");
            createSystemWalletIfNotExists(systemFinanceUser, UUID.fromString(adminWalletUsdId), "USD");

            // INIT CATEGORIES (Tools, Courses, Services)
            // tắt đi vì k cần nx
//            initCategories();

            // INIT BANKS
            initBanks();
        };
    }

    // Hàm chung để tạo ví theo ID và loại tiền
    private void createSystemWalletIfNotExists(Users adminUser, UUID walletId, String currency) {
        Optional<Wallets> existingOpt = walletRepository.findByUserIdAndCurrency(adminUser.getId(), currency);

        if (existingOpt.isPresent()) {
            Wallets existingWallet = existingOpt.get();
            if (!existingWallet.getId().equals(walletId)) {
                log.warn("Phát hiện ví hệ thống ({}) cũ bị sai ID. Tiến hành dọn dẹp...", currency);
                walletRepository.delete(existingWallet);
                walletRepository.flush();
            } else {
                return;
            }
        }

        Wallets systemWallet = Wallets.builder()
                .id(walletId)
                .user(adminUser)
                .balance(BigDecimal.ZERO)
                .currency(currency)
                .type(WalletTypeEnum.EARNING) // Bắt buộc phải có loại ví
                .build();

        walletRepository.save(systemWallet);
        log.info("System Wallet ({}) created successfully with ID: {}", currency, walletId);
    }

    private void createRoleIfNotExists(String roleCode) {
        if (!roleRepository.existsByCode(roleCode)) {
            roleRepository.save(Roles.builder().code(roleCode).build());
        }
    }

    private void initCategories() {
        createCategoryIfNotExists("Tools", "tools", "Các công cụ hỗ trợ MMO, Marketing");
        createCategoryIfNotExists("Courses", "courses", "Các khóa học Online chất lượng");
        createCategoryIfNotExists("Resources", "resources", "Tài nguyên số: tài liệu, template, source code");
        createCategoryIfNotExists("Services", "services", "Dịch vụ phần mềm và tài khoản");
        createCategoryIfNotExists("Other", "other", "Những dịch vụ khác");
        createCategoryIfNotExists("Chatbot", "chatbot", "Chat bot");
    }

    private void createCategoryIfNotExists(String name, String slug, String description) {
        if (categoryRepository.existsBySlug(slug)) {
            return;
        }
        Category category = Category.builder()
                .name(name)
                .slug(slug)
                .description(description)
                .status(CategoryStatusEnum.ACTIVE)
                .parent(null) // Root category
                .build();
        categoryRepository.save(category);
        log.info("Category '{}' created.", name);
    }

    private void createSystemSellerProfileIfNotExists(Users adminUser) {
        if (sellerProfileRepository.findByUser(adminUser).isEmpty()) {
            SellerProfiles systemProfile = SellerProfiles.builder()
                    .user(adminUser)
                    .status(SellerStatusEnum.APPROVED)
                    .build();

            sellerProfileRepository.save(systemProfile);
            log.info("System Seller License created for Admin.");
        }

        List<ShopMembers> adminShops = shopMemberRepository.findAllByUserAndIsActiveTrue(adminUser);
        if (adminShops.isEmpty()) {
            ShopProfiles systemShop = ShopProfiles.builder()
                    .shopName("System Store")
                    .shopDescription("Gian hàng chính thức của hệ thống MMO Grocery.")
                    .email(adminUser.getContactEmail())
                    .phone("0999999999")
                    .shopUrlSlug("system-store")
                    .build();

            systemShop = shopProfileRepository.save(systemShop);

            // Phân quyền Admin làm OWNER của cái Shop này
            ShopMembers ownerMember = ShopMembers.builder()
                    .user(adminUser)
                    .shop(systemShop)
                    .role(ShopRoleEnum.OWNER)
                    .isActive(true)
                    .build();

            shopMemberRepository.save(ownerMember);
            log.info("System Store (ShopProfiles) created successfully.");
        }
    }

    // [NEW] Tạo danh sách ngân hàng
    private void initBanks() {
        // Dữ liệu từ yêu cầu: Code - ShortName - FullName - BIN
        List<BankInitData> bankList = Arrays.asList(
                new BankInitData("MB", "MB", "Ngân hàng Quân đội", "970422"),
                new BankInitData("MBBank", "MB", "Ngân hàng Quân đội", "970422"),
                new BankInitData("VCB", "VCB", "Ngân hàng Vietcombank", "970436"),
                new BankInitData("VIETCOMBANK", "VCB", "Ngân hàng Vietcombank", "970436"),
                new BankInitData("TCB", "TCB", "Ngân hàng Techcombank", "970407"),
                new BankInitData("ACB", "ACB", "Ngân hàng Á Châu", "970416"),
                new BankInitData("BIDV", "BIDV", "Ngân hàng BIDV", "970418"),
                new BankInitData("VPB", "VPB", "Ngân hàng VPBank", "970432")
        );

        for (BankInitData b : bankList) {
            if (!bankRepository.existsByCodeIgnoreCase(b.code)) {
                bankRepository.save(Banks.builder()
                        .code(b.code)
                        .shortName(b.shortName)
                        .fullName(b.fullName)
                        .bin(b.bin)
                        .isActive(true)
                        .build());
                log.info("Bank '{}' created.", b.code);
            }
        }
    }

    private Users createSystemFinanceUser(String systemEmail, String systemPassword) {
        // Kiểm tra xem đã có user này chưa
        if (userIdentityRepository.existsByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, systemEmail)) {
            return userRepository.findByContactEmail(systemEmail).orElseThrow();
        }

        Roles adminRole = roleRepository.findByCode("ADMIN").orElseThrow();

        // Tạo User
        Users financeUser = Users.builder()
                .fullName("System Revenue Holder") // Tên hiển thị rõ ràng
                .contactEmail(systemEmail)
                .userRole(adminRole)
                .verified(true)
                .status(UserStatusEnum.ACTIVE)
                .referralCode("SYS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase())
                .build();
        financeUser = userRepository.save(financeUser);

        // Tạo Identity (Password random cực dài để không ai login được)
        UserIdentity identity = UserIdentity.builder()
                .user(financeUser)
                .provider(IdentityProviderEnum.LOCAL)
                .providerUserId(systemEmail)
                .email(systemEmail)
                .passwordHash(passwordEncoder.encode(systemPassword))
                .verified(true)
                .build();
        userIdentityRepository.save(identity);

        log.info(">>> SYSTEM VIRTUAL ADMIN CREATED: " + systemEmail);
        return financeUser;
    }

    // Class DTO nội bộ để lưu data init bank cho gọn code
    private record BankInitData(String code, String shortName, String fullName, String bin) {}
}
