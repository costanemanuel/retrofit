package com.retrofit.backend.repository;

import com.retrofit.backend.entity.Garment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface GarmentRepository extends JpaRepository<Garment, Long> {
    
    // Custom Query 1 (JPQL): Caută haine după categorie și material
    @Query("SELECT g FROM Garment g WHERE g.category.name = :categoryName AND g.fabric = :fabric")
    List<Garment> findByCategoryAndFabric(@Param("categoryName") String categoryName, @Param("fabric") String fabric);

    // Custom Query 2 (Native SQL): Cele mai noi 5 piese adăugate în catalog
    @Query(value = "SELECT * FROM garments ORDER BY id DESC LIMIT 5", nativeQuery = true)
    List<Garment> findTop5NewestGarments();
}