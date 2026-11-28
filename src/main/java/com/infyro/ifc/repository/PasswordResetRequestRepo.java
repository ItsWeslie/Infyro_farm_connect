package com.infyro.ifc.repository;

import com.infyro.ifc.model.PasswordResetRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface PasswordResetRequestRepo
        extends JpaRepository<PasswordResetRequest, Long> {

    @Query("""
            SELECT p FROM PasswordResetRequest p
            WHERE p.user.id = :userId
            AND p.revokedAt IS NULL
            AND p.consumedAt IS NULL
            ORDER BY p.createdAt DESC, p.id DESC
            LIMIT 1
            """)
    Optional<PasswordResetRequest> findActiveRequest(
            @Param("userId") Long userId
    );

    @Query("""
            SELECT p FROM PasswordResetRequest p
            WHERE p.resetTokenHash = :tokenHash
            """)
    Optional<PasswordResetRequest> findByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    @Query("""
            SELECT p.user.id FROM PasswordResetRequest p
            WHERE p.resetTokenHash = :tokenHash
            """)
    Optional<Long> findUserIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE PasswordResetRequest p
            SET p.revokedAt = :now
            WHERE p.user.id = :userId
            AND p.revokedAt IS NULL
            AND p.consumedAt IS NULL
            """)
    int revokeActiveRequests(
            @Param("userId") Long userId,
            @Param("now") Instant now
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p FROM PasswordResetRequest p
        WHERE p.user.id = :userId
        ORDER BY p.createdAt DESC, p.id DESC
        LIMIT 1
        """)
    Optional<PasswordResetRequest> findLatestRequest(
            @Param("userId") Long userId
    );
}
