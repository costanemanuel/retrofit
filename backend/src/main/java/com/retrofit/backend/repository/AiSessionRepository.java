package com.retrofit.backend.repository;

import com.retrofit.backend.entity.AiSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AiSessionRepository extends JpaRepository<AiSession, Long> {
    List<AiSession> findByUserIdOrderByStartedAtDesc(Long userId);
    Optional<AiSession> findByIdAndUserId(Long id, Long userId);
}
