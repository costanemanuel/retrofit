package com.retrofit.backend.repository;

import com.retrofit.backend.entity.OutfitLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OutfitLogRepository extends JpaRepository<OutfitLog, Long> {
    List<OutfitLog> findByUserIdOrderByWornDateDescCreatedAtDesc(Long userId);
    Optional<OutfitLog> findByIdAndUserId(Long id, Long userId);
    List<OutfitLog> findByItemsId(Long itemId);
    List<OutfitLog> findByUserId(Long userId);

    /** De câte ori a fost purtată fiecare piesă, descrescător. Fiecare rând: [idPiesă, număr]. */
    @Query("SELECT i.id, COUNT(o) FROM OutfitLog o JOIN o.items i WHERE o.user.id = :userId "
            + "GROUP BY i.id ORDER BY COUNT(o) DESC")
    List<Object[]> countWearsPerItem(@Param("userId") Long userId, Pageable pageable);
}