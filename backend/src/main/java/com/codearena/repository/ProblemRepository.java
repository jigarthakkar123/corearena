package com.codearena.repository;

import com.codearena.model.entity.Problem;
import com.codearena.model.enums.Difficulty;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProblemRepository extends JpaRepository<Problem, Long> {
    Optional<Problem> findBySlug(String slug);
    boolean existsBySlug(String slug);
    List<Problem> findAllByOrderByIdAsc();
    List<Problem> findByDifficultyOrderByIdAsc(Difficulty difficulty);
}
