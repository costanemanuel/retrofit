package com.retrofit.backend.repository;

import com.retrofit.backend.entity.WishlistPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistPhotoRepository extends JpaRepository<WishlistPhoto, Long> {}
