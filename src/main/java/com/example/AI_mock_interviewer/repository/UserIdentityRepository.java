package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.dto.response.AuthUserProjectionResponse;
import com.example.AI_mock_interviewer.entity.UserIdentity;
import com.example.AI_mock_interviewer.enums.IdentityProviderEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
@Repository
public interface UserIdentityRepository extends JpaRepository<UserIdentity, UUID> {
    boolean existsByProviderAndProviderUserId(
            IdentityProviderEnum provider,
            String providerUserId
    );

    Optional<UserIdentity> findByProviderAndProviderUserId(
            IdentityProviderEnum provider,
            String providerUserId
    );

    // ===================== LOCAL LOGIN =====================
    @Query("""
        SELECT new com.example.AI_mock_interviewer.dto.response.AuthUserProjectionResponse(
            user.id,
            userIdentity.providerUserId,
            user.referralCode,
            userIdentity.passwordHash,
            user.userRole.code,
            user.status,
            user.fullName,
            user.avatarUrl,
            userIdentity.mustChangePassword,
            user.contactEmail,
            CAST(NULL AS uuid)
        )
        FROM UserIdentity userIdentity
        JOIN userIdentity.user user
        WHERE userIdentity.providerUserId = :email
          AND userIdentity.provider = com.example.AI_mock_interviewer.enums.IdentityProviderEnum.LOCAL
    """)
    Optional<AuthUserProjectionResponse> findLocalAuthUserByEmail(
            @Param("email") String email
    );

    @Query("""
        SELECT new com.example.AI_mock_interviewer.dto.response.AuthUserProjectionResponse(
            user.id,
            userIdentity.providerUserId,
            user.referralCode,
            userIdentity.passwordHash,
            user.userRole.code,
            user.status,
            user.fullName,
            user.avatarUrl,
            userIdentity.mustChangePassword,
            user.contactEmail,
            CAST(NULL AS uuid)
        )
        FROM UserIdentity userIdentity
        JOIN userIdentity.user user
        WHERE userIdentity.providerUserId = :email
    """)
    Optional<AuthUserProjectionResponse> findAuthUserByEmail(
            @Param("email") String email
    );

    /**
     * Find UserIdentity by user ID
     */
    Optional<UserIdentity> findByUserId(UUID userId);

    /**
     * Find all UserIdentity by user
     */
    List<UserIdentity> findAllByUserId(UUID userId);
}
