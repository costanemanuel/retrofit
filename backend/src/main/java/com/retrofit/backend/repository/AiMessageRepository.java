package com.retrofit.backend.repository;

import com.retrofit.backend.entity.AiMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AiMessageRepository extends JpaRepository<AiMessage, Long> {

    List<AiMessage> findBySessionIdOrderByTimestampAscIdAsc(Long sessionId);

    /** Ultimele N mesaje dintr-o conversație (în ordine descrescătoare; se inversează în service). */
    List<AiMessage> findBySessionIdOrderByTimestampDescIdDesc(Long sessionId, Pageable pageable);

    /** Câte mesaje a trimis un user către AI de la un anumit moment (pentru limita zilnică). */
    @Query("SELECT COUNT(m) FROM AiMessage m WHERE m.session.user.id = :userId "
            + "AND m.sender = 'USER' AND m.timestamp >= :since")
    long countUserMessagesSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);
}
