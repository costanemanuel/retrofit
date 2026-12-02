package com.retrofit.backend.repository;
import com.retrofit.backend.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CategoryRepository extends JpaRepository<Category, Long> {}