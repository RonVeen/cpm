package com.ronveen.pipeline.category;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends ListCrudRepository<Category, Long> {

    List<Category> findAllByOrderByNameAsc();

    Optional<Category> findByNameIgnoreCase(String name);

    @Query("SELECT COUNT(*) > 0 FROM article_categories WHERE category_id = :categoryId")
    boolean isReferencedByArticles(@Param("categoryId") Long categoryId);
}
