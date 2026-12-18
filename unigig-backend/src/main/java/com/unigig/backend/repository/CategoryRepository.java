package com.unigig.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.unigig.backend.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByNameIgnoreCase(String name);
    List<Category> findAllByOrderByNameAsc();
}