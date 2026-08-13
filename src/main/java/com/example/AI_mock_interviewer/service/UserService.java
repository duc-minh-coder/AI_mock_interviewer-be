package com.example.AI_mock_interviewer.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.Pagination;
import com.example.AI_mock_interviewer.dto.request.UpdateProfileRequest;
import com.example.AI_mock_interviewer.dto.request.UserSearchRequest;
import com.example.AI_mock_interviewer.dto.response.*;
import com.example.AI_mock_interviewer.entity.*;
import com.example.AI_mock_interviewer.enums.IdentityProviderEnum;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.repository.*;
import com.example.AI_mock_interviewer.utils.SecurityUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class UserService {
    InvalidTokenRepository invalidatedTokenRepository;
    UserIdentityRepository userIdentityRepository;
    UserRepository userRepository;
    Cloudinary cloudinary;
    CloudinaryService cloudinaryService;

    @Transactional(readOnly = true)
    public ApiResponse<List<UserResponse>> getListUserResponse(UserSearchRequest request, int page, int size) {
        if (!SecurityUtils.isAdmin()) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<Users> userList = userRepository.searchUsers(
                request.getEmail(),
                request.getRoleCode(),
                pageable
        );

        List<UserResponse> data = userList.stream().map(user -> UserResponse.builder()
                .id(user.getId())
                .mailAccount(user.getIdentity().getProviderUserId())
                .fullName(user.getFullName())
                .contactEmail(user.getContactEmail())
                .contactPhone(user.getContactPhone())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getUserRole().getCode())
                .accountVerified(user.isVerified())
                .identityVerified(user.getIdentity().getVerified())
                .createdAt(user.getCreatedAt())
                .build()
        ).toList();

        Pagination pagination = Pagination.builder()
                .total((int) userList.getTotalElements())
                .per_page(userList.getSize())
                .current_page(userList.getNumber() + 1)
                .last_page(userList.getTotalPages())
                .from(userList.getNumber() * userList.getSize() + 1)
                .to(userList.getNumber() * userList.getSize() + data.size())
                .build();

        return ApiResponse.<List<UserResponse>>builder()
                .code(200)
                .message("Lấy danh sách user thành công")
                .result(data)
                .pagination(pagination)
                .build();
    }

    @Transactional(readOnly = true)
    public ApiResponse<UserProfileDetailResponse> getProfileDetail() {
        String tokenUserId = null;
        String provider = null;
        String providerUserId = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getCredentials() instanceof org.springframework.security.oauth2.jwt.Jwt jwt) {
            tokenUserId = jwt.getClaimAsString("userId");
            provider = jwt.getClaimAsString("provider");
        }

        assert provider != null;

        IdentityProviderEnum identityProvider = IdentityProviderEnum.valueOf(provider.toUpperCase());

        if (tokenUserId == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        UUID userId = SecurityUtils.getCurrentUserId();

        Users user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        UserIdentity userIdentity = userIdentityRepository.findByProviderAndProviderUserId(identityProvider, providerUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        List<UserIdentity> identities = userIdentityRepository.findAllByUserId(userId);

        UserIdentity localIdentity = identities.stream()
                .filter(i -> i.getProvider() == IdentityProviderEnum.LOCAL)
                .findFirst()
                .orElse(null);

        Boolean emailVerified = user.isVerified();
        Boolean phoneVerified = identities.stream()
                .filter(i -> i.getPhone() != null)
                .map(UserIdentity::getVerified)
                .findFirst()
                .orElse(false);

        Boolean mustChangePassword = localIdentity != null
                ? (localIdentity.getMustChangePassword() != null ? localIdentity.getMustChangePassword() : false)
                : false;

        String role = user.getUserRole() != null
                ? user.getUserRole().getCode().toUpperCase()
                : "USER";

        UserProfileDetailResponse profileDetail = UserProfileDetailResponse.builder()
                .userId(user.getId().toString())
                .email(user.getContactEmail())
                .role(role)
                .fullname(user.getFullName())
                .avatar(user.getAvatarUrl())
                .mustChangePassword(mustChangePassword)
                .phone(user.getContactPhone())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .emailVerified(emailVerified)
                .phoneVerified(phoneVerified)
                .provider(userIdentity.getProvider().name())
                .build();

        return ApiResponse.<UserProfileDetailResponse>builder()
                .code(200)
                .result(profileDetail)
                .message("Lấy thông tin profile thành công.")
                .build();
    }

    @Transactional
    public ApiResponse<UserProfileDetailResponse> updateProfile(UpdateProfileRequest request, MultipartFile avatarFile) {
        UUID userId = SecurityUtils.getCurrentUserId();

        Users user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));


        if (request.getFullname() != null && !request.getFullname().isBlank()) {
            user.setFullName(request.getFullname());
        }

        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            user.setContactPhone(request.getPhone());
        }

        if (avatarFile != null && !avatarFile.isEmpty()) {
            try {
                Map<String, Object> uploadResult = cloudinary.uploader().upload(
                        avatarFile.getBytes(),
                        ObjectUtils.asMap(
                                "folder", "avatars",
                                "public_id", "user_" + userId,
                                "overwrite", true,
                                "resource_type", "image"
                        )
                );
                String avatarUrl = (String) uploadResult.get("secure_url");
                user.setAvatarUrl(avatarUrl);
            } catch (IOException e) {
                log.error("Failed to upload avatar: {}", e.getMessage());
                throw new AppException(ErrorCode.FILE_UPLOAD_FAILED);
            }
        }
        user.setUpdatedAt(Instant.now());
        try {
            userRepository.saveAndFlush(user);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // Lấy nội dung lỗi chi tiết từ Database (bao gồm cả cause)
            String errorMessage = e.getRootCause() != null ? e.getRootCause().getMessage() : e.getMessage();

            if (errorMessage != null && errorMessage.contains("uk_users_telegram_chat_id")) {
                throw new AppException(ErrorCode.TELEGRAM_CHAT_ID_EXISTED);
            }

            throw e;
        }

        return buildUpdateProfileResponse(user);
    }

    @Transactional(readOnly = true)
    public Users getUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    public String getIdentityEmail(String chatId) {
        Users user = userRepository.findByTelegramChatId(chatId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        return user.getIdentity().getProviderUserId();
    }

    private ApiResponse<UserProfileDetailResponse> buildUpdateProfileResponse(Users user) {
        List<UserIdentity> identities = userIdentityRepository.findAllByUserId(user.getId());

        UserIdentity localIdentity = identities.stream()
                .filter(i -> i.getProvider() == IdentityProviderEnum.LOCAL)
                .findFirst()
                .orElse(null);

        Boolean emailVerified = user.isVerified();
        Boolean phoneVerified = identities.stream()
                .filter(i -> i.getPhone() != null)
                .map(UserIdentity::getVerified)
                .findFirst()
                .orElse(false);

        Boolean mustChangePassword = localIdentity != null
                ? (localIdentity.getMustChangePassword() != null ? localIdentity.getMustChangePassword() : false)
                : false;

        String role = user.getUserRole() != null
                ? user.getUserRole().getCode().toUpperCase()
                : "USER";

        UserProfileDetailResponse profileDetail = UserProfileDetailResponse.builder()
                .userId(user.getId().toString())
                .email(user.getContactEmail())
                .role(role)
                .fullname(user.getFullName())
                .avatar(user.getAvatarUrl())
                .mustChangePassword(mustChangePassword)
                .phone(user.getContactPhone())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .emailVerified(emailVerified)
                .phoneVerified(phoneVerified)
                .build();

        return ApiResponse.<UserProfileDetailResponse>builder()
                .code(200)
                .result(profileDetail)
                .message("Cập nhật profile thành công.")
                .build();
    }
}