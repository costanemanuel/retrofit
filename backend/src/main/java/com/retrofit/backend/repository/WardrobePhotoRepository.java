package com.retrofit.backend.repository;

import com.retrofit.backend.entity.WardrobePhoto;
import org.springframework.data.jpa.repository.JpaRepository;

/** Pozele pieselor. Id-ul e chiar id-ul piesei. */
public interface WardrobePhotoRepository extends JpaRepository<WardrobePhoto, Long> {}
