package com.retrofit.backend.repository;

import com.retrofit.backend.entity.WardrobeItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WardrobeItemRepository extends JpaRepository<WardrobeItem, Long> {
    List<WardrobeItem> findByUserIdOrderByIdDesc(Long userId);
    Optional<WardrobeItem> findByIdAndUserId(Long id, Long userId);
    List<WardrobeItem> findByIdInAndUserId(List<Long> ids, Long userId);
    long countByUserId(Long userId);

    // --- Custom queries pentru statistici și asortare ---

    /** Câte piese are userul în fiecare categorie. Fiecare rând: [categorie, număr]. */
    @Query("SELECT w.category, COUNT(w) FROM WardrobeItem w WHERE w.user.id = :userId "
            + "GROUP BY w.category ORDER BY COUNT(w) DESC")
    List<Object[]> countByCategory(@Param("userId") Long userId);

    /** Piesele care nu apar în nicio ținută din jurnal (cele mai vechi primele). */
    @Query("SELECT w FROM WardrobeItem w WHERE w.user.id = :userId AND NOT EXISTS "
            + "(SELECT o FROM OutfitLog o JOIN o.items i WHERE i.id = w.id) ORDER BY w.addedAt ASC")
    List<WardrobeItem> findNeverWorn(@Param("userId") Long userId);

    /** Piese din alte categorii decât piesa dată (candidați pentru asortare). */
    @Query("SELECT w FROM WardrobeItem w WHERE w.user.id = :userId AND w.id <> :itemId "
            + "AND (w.category IS NULL OR LOWER(w.category) <> LOWER(:category))")
    List<WardrobeItem> findFromOtherCategories(@Param("userId") Long userId,
                                              @Param("itemId") Long itemId,
                                              @Param("category") String category);
}