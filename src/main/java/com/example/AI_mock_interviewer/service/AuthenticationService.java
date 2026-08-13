package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.dto.request.*;
import com.example.AI_mock_interviewer.dto.response.AuthUserProjectionResponse;
import com.example.AI_mock_interviewer.dto.response.AuthenticationResponse;
import com.example.AI_mock_interviewer.dto.response.IntrospectResponse;
import com.example.AI_mock_interviewer.entity.*;
import com.example.AI_mock_interviewer.enums.IdentityProviderEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.InvalidTokenRepository;
import com.example.AI_mock_interviewer.repository.RoleRepository;
import com.example.AI_mock_interviewer.repository.UserIdentityRepository;
import com.example.AI_mock_interviewer.repository.UserRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {
    InvalidTokenRepository invalidatedTokenRepository;
    UserIdentityRepository userIdentityRepository;
    UserRepository userRepository;
    RoleRepository roleRepository;

    EmailService emailService;
    OTPService otpService;

    @NonFinal
    @Value("${app.jwt.signerKey}")
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${app.jwt.valid-duration}")
    protected long VALID_DURATION;

    @NonFinal
    @Value("${app.jwt.refreshable-duration}")
    protected long REFRESHABLE_DURATION;

    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    @Transactional
    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        // Tìm UserIdentity (không dùng projection)
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, request.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        Users user = identity.getUser();

        boolean authenticated = false;
        boolean usedTempPassword = false;

        if (identity.getPasswordHash() != null) {
            authenticated = passwordEncoder.matches(request.getPassword(), identity.getPasswordHash());
        }

        if (!authenticated
                && identity.getTempPasswordHash() != null
                && identity.getTempPasswordExpiredAt() != null
                && identity.getTempPasswordExpiredAt().isAfter(Instant.now())) {

            authenticated = passwordEncoder.matches(
                    request.getPassword(),
                    identity.getTempPasswordHash()
            );
            usedTempPassword = authenticated;
        }

        if (!authenticated) {
            throw new AppException(ErrorCode.PASSWORD_INVALID);
        }

        // Nếu login bằng temp password -> chuyển thành password chính
        if (usedTempPassword) {
            identity.setPasswordHash(identity.getTempPasswordHash());
            identity.setTempPasswordHash(null);
            identity.setTempPasswordExpiredAt(null);

            identity.setMustChangePassword(true); // Bắt buộc đổi mật khẩu ngay
            userIdentityRepository.save(identity);
        }

        // Generate tokens
        AuthUserProjectionResponse authUser = buildAuthUserProjection(identity);
        var accessToken = generateAccessToken(authUser, identity.getProviderUserId(), "LOCAL");
        var refreshToken = generateRefreshToken(authUser, identity.getProviderUserId(), "LOCAL");

        return AuthenticationResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .isAuthenticated(true)
                .build();
    }

    @Transactional
    public void register(RegisterRequest request) {
        // Check trùng email
        if (userIdentityRepository.existsByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, request.getEmail())) {
            throw new AppException(ErrorCode.USER_EXISTED);
        }

        // Tìm Role mặc định (USER)
        Roles userRole = roleRepository.findById("USER")
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

        String uniqueReferralCode = generateUniqueReferralCode();

        // Tạo User trước (không set userRoles ở đây)
        Users newUser = Users.builder()
                .fullName(request.getFullName())
                .contactEmail(request.getEmail())
                .userRole(userRole)
                .verified(false)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        // Lưu user để có id
        newUser = userRepository.save(newUser);

        // Tạo Identity
        UserIdentity identity = UserIdentity.builder()
                .user(newUser)
                .provider(IdentityProviderEnum.LOCAL)
                .providerUserId(request.getEmail())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .verified(false)
                .mustChangePassword(false)
                .createdAt(Instant.now())
                .build();
        userIdentityRepository.save(identity);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Kiểm tra mật khẩu cũ
        if (!passwordEncoder.matches(request.getOldPassword(), identity.getPasswordHash())) {
            throw new AppException(ErrorCode.PASSWORD_INVALID);
        }

        // Đổi mật khẩu mới
        identity.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));

        identity.setMustChangePassword(false);
        identity.setTempPasswordHash(null);
        identity.setTempPasswordExpiredAt(null);

        userIdentityRepository.save(identity);
    }

    @Transactional
    public void sendResetPasswordOtp(ForgotPasswordRequest request) {
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, request.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Tạo mật khẩu tạm (8 số)
        String tempPassword = String.format("%08d", new java.util.Random().nextInt(100000000));

        // Lưu vào DB (hash)
        identity.setTempPasswordHash(passwordEncoder.encode(tempPassword));
        identity.setTempPasswordExpiredAt(Instant.now().plus(15, ChronoUnit.MINUTES)); // Hết hạn sau 15 phút
        identity.setMustChangePassword(true); // Bắt buộc đổi sau khi login

        userIdentityRepository.save(identity);

        // Gửi email
        emailService.sendNewPassword(request.getEmail(), tempPassword);
    }

    @Transactional
    public void resetPasswordWithTempPassword(ResetPasswordRequest request) {
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, request.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Kiểm tra temp password
        if (identity.getTempPasswordHash() == null
                || identity.getTempPasswordExpiredAt() == null
                || identity.getTempPasswordExpiredAt().isBefore(Instant.now())) {
            throw new AppException(ErrorCode.TEMP_PASSWORD_EXPIRED);
        }

        // Verify temp password
        if (!passwordEncoder.matches(request.getTempPassword(), identity.getTempPasswordHash())) {
            throw new AppException(ErrorCode.TEMP_PASSWORD_INVALID);
        }

        // Đổi password mới
        identity.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        identity.setTempPasswordHash(null);
        identity.setTempPasswordExpiredAt(null);
        identity.setMustChangePassword(false);

        userIdentityRepository.save(identity);
    }

    public AuthUserProjectionResponse getMyProfile(String email) {
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        return buildAuthUserProjection(identity);
    }

    private AuthUserProjectionResponse buildAuthUserProjection(UserIdentity identity) {
        Users user = identity.getUser();

        return AuthUserProjectionResponse.builder()
                .userId(user.getId())
                .email(identity.getEmail())
                .role(user.getUserRole().getCode())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .mustChangePassword(identity.getMustChangePassword())
                .contactEmail(user.getContactEmail())
                .build();
    }

    private String generateAccessToken(AuthUserProjectionResponse user, String providerUserId, String provider) {
        return generateToken(user, providerUserId, provider, "access", VALID_DURATION);
    }

    private String generateRefreshToken(AuthUserProjectionResponse user, String providerUserId, String provider) {
        return generateToken(user, providerUserId, provider, "refresh", REFRESHABLE_DURATION);
    }

    private String generateToken(AuthUserProjectionResponse user, String providerUserId, String provider, String type, long duration) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(providerUserId)
                .issuer("ducminh.dev")
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(Instant.now().plus(duration, ChronoUnit.SECONDS)))
                .jwtID(UUID.randomUUID().toString())
                .claim("userId", user.getUserId().toString())
                .claim("scope", buildScope(user))
                .claim("type", type)
                .claim("provider", provider)
                .claim("contactEmail", user.getContactEmail())
                .claim("fullName", user.getFullName())
                .build();

        JWSObject jws = new JWSObject(header, new Payload(claims.toJSONObject()));
        try {
            jws.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jws.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException(e);
        }
    }

    private String buildScope(AuthUserProjectionResponse user) {
        StringJoiner stringJoiner = new StringJoiner(" ");
        if (user.getRole() != null) {
            stringJoiner.add("ROLE_" + user.getRole());
        }
        return stringJoiner.toString();
    }

    // Token validation methods remain the same
    public IntrospectResponse introspect(IntrospectRequest request) {
        var token = request.getToken();
        boolean isValid = true;
        try {
            verifyToken(token, false);
        } catch (Exception e) {
            isValid = false;
        }
        return IntrospectResponse.builder().valid(isValid).build();
    }

    private SignedJWT verifyToken(String token, boolean isRefresh) throws JOSEException, ParseException {
        JWSVerifier jwsVerifier = new MACVerifier(SIGNER_KEY.getBytes());
        SignedJWT signedJWT = SignedJWT.parse(token);

        Date expiryTime = (isRefresh) ?
                new Date(signedJWT.getJWTClaimsSet().getIssueTime()
                        .toInstant().plus(REFRESHABLE_DURATION, ChronoUnit.SECONDS).toEpochMilli()) :
                signedJWT.getJWTClaimsSet().getExpirationTime();

        var verified = signedJWT.verify(jwsVerifier);

        if (!(verified && expiryTime.after(new Date())))
            throw new AppException(ErrorCode.UNAUTHORIZED);

        if (invalidatedTokenRepository.existsById(signedJWT.getJWTClaimsSet().getJWTID()))
            throw new AppException(ErrorCode.UNAUTHORIZED);

        return signedJWT;
    }

    public void logout(LogoutRequest request) {
        try {
            var jwtToken = verifyToken(request.getToken(), true);
            String jti = jwtToken.getJWTClaimsSet().getJWTID();
            Date expiryTime = jwtToken.getJWTClaimsSet().getExpirationTime();

            InvalidatedToken invalidatedToken = InvalidatedToken.builder()
                    .id(jti)
                    .expiryTime(expiryTime)
                    .build();

            invalidatedTokenRepository.save(invalidatedToken);
        } catch (Exception e) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
    }

    @Transactional
    public AuthenticationResponse refreshToken(RefreshRequest request) throws ParseException, JOSEException {
        var signedJWT = verifyToken(request.getToken(), true);
        var claims = signedJWT.getJWTClaimsSet();

        if (!"refresh".equals(claims.getStringClaim("type"))) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

//        invalidatedTokenRepository.save(InvalidatedToken.builder()
//                .id(claims.getJWTID())
//                .expiryTime(claims.getExpirationTime())
//                .build());

        invalidatedTokenRepository.insertIgnore(
                claims.getJWTID(),
                claims.getExpirationTime()
        );

        var email = claims.getSubject();
        var provider = claims.getStringClaim("provider");

        IdentityProviderEnum providerEnum;
        try {
            providerEnum = IdentityProviderEnum.valueOf(provider);
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(providerEnum, email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        AuthUserProjectionResponse authUser = buildAuthUserProjection(identity);
        var newAccessToken = generateAccessToken(authUser, identity.getProviderUserId(), provider);
        var newRefreshToken = generateRefreshToken(authUser, identity.getProviderUserId(), provider);

        return AuthenticationResponse.builder()
                .token(newAccessToken)
                .refreshToken(newRefreshToken)
                .isAuthenticated(true)
                .build();
    }

    public AuthenticationResponse generateTokenPairForOAuth2(String email, String provider) {
        var authUser = userIdentityRepository.findAuthUserByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        var accessToken = generateAccessToken(authUser, email, provider);
        var refreshToken = generateRefreshToken(authUser, email, provider);

        return AuthenticationResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .isAuthenticated(true)
                .build();
    }

    // API này người dùng sẽ gọi sau khi nhận được mail: POST /auth/verify
    @Transactional
    public AuthenticationResponse verifyRegistration(VerifyOtpRequest request) {
        // 1. Validate OTP
        otpService.verifyOtp(request.getEmail(), request.getOtpCode());

        // 2. Tìm user identity
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, request.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // 3. Cập nhật trạng thái đã verify
        if (identity.getVerified()) {
            throw new AppException(ErrorCode.USER_ALREADY_VERIFIED);
        }

        identity.setVerified(true);
        identity.getUser().setVerified(true); // Update cả bảng User nếu cần

        userIdentityRepository.save(identity);
        userRepository.save(identity.getUser());

        // 4. (Optional) Tự động đăng nhập luôn cho người dùng sau khi verify
        AuthUserProjectionResponse authUser = buildAuthUserProjection(identity);
        var accessToken = generateAccessToken(authUser, identity.getProviderUserId(), "LOCAL");
        var refreshToken = generateRefreshToken(authUser, identity.getProviderUserId(), "LOCAL");

        return AuthenticationResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .isAuthenticated(true)
                .build();
    }

    public boolean isTokenValid(String token) {
        try {
            // introspect kiểm tra signature + expiry + blacklist
            return introspect(IntrospectRequest.builder()
                    .token(token)
                    .build()
            ).isValid();
        } catch (Exception e) {
            return false;
        }
    }

    // [NEW API 2] Gửi lại OTP xác thực (Resend)
    // API này dùng khi user làm mất mã hoặc mã hết hạn: POST /auth/resend-verification
    @Transactional
    public void resendRegistrationOtp(String email) {
        UserIdentity identity = userIdentityRepository
                .findByProviderAndProviderUserId(IdentityProviderEnum.LOCAL, email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (identity.getVerified()) {
            throw new AppException(ErrorCode.USER_ALREADY_VERIFIED);
        }

        // Gọi service gửi lại OTP
        otpService.sendOtp(email, identity.getUser());
    }

//    private String generateUniqueReferralCode() {
//        String code;
//        boolean isUnique = false;
//        do {
//            // Sinh mã 8 ký tự ngẫu nhiên (chữ IN HOA + SỐ)
//            code = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
//            // Kiểm tra xem mã này đã ai dùng chưa
//            if (!userRepository.existsByReferralCode(code)) {
//                isUnique = true;
//            }
//        } while (!isUnique);
//        return code;
//    }

    public String generateUniqueReferralCode() {
        String code;
        boolean isUnique = false;
        int retry = 0;

        do {
            // Sinh mã 8 ký tự
            code = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            // Kiểm tra trùng trong DB
            if (!userRepository.existsByReferralCode(code)) {
                isUnique = true;
            }

            retry++;
            // Backup plan: Nếu thử 10 lần vẫn trùng (hiếm), tăng độ dài lên để thoát vòng lặp
            if (retry > 10) {
                code = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
                break;
            }
        } while (!isUnique);

        return code;
    }
}