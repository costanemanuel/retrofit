package com.retrofit.backend.repository;

import com.retrofit.backend.entity.PasswordResetToken;
import com.retrofit.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /** Câte link-uri a cerut userul de la un moment dat încoace (limită anti-spam). */
    long countByUserAndCreatedAtAfter(User user, LocalDateTime since);

    /** După o resetare reușită, celelalte link-uri ale userului nu mai sunt valabile. */
    @Modifying
    @Query("delete from PasswordResetToken t where t.user = :user")
    void deleteAllForUser(@Param("user") User user);
}
