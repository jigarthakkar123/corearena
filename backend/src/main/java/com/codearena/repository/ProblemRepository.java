package com.codearena.repository;

import com.codearena.model.entity.Problem;
import com.codearena.model.enums.Difficulty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProblemRepository extends JpaRepository<Problem, Long> {
    Optional<Problem> findBySlug(String slug);
    boolean existsBySlug(String slug);

    @Query("""
        SELECT p FROM Problem p
        WHERE (:difficulty IS NULL OR p.difficulty = :difficulty)
          AND (:search IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(p.tags) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY p.id ASC
        """)
    List<Problem> searchProblems(@Param("difficulty") Difficulty difficulty, @Param("search") String search);
}
