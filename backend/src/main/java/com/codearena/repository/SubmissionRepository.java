package com.codearena.repository;

import com.codearena.model.entity.Submission;
import com.codearena.model.enums.Verdict;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    @Query("SELECT s FROM Submission s JOIN FETCH s.problem JOIN FETCH s.user LEFT JOIN FETCH s.contest WHERE s.id = :id")
    Optional<Submission> findByIdWithProblem(@Param("id") Long id);
    List<Submission> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Submission> findByUserIdAndProblemIdOrderByCreatedAtDesc(Long userId, Long problemId);
    List<Submission> findByContestIdOrderByCreatedAtAsc(Long contestId);

    long countByUserId(Long userId);
    long countByUserIdAndVerdict(Long userId, Verdict verdict);

    @Query("SELECT COUNT(DISTINCT s.problem.id) FROM Submission s WHERE s.user.id = :userId AND s.verdict = 'ACCEPTED'")
    long countDistinctSolvedProblemsByUserId(@Param("userId") Long userId);

    @Query("SELECT DISTINCT s.problem.id FROM Submission s WHERE s.user.id = :userId AND s.verdict = 'ACCEPTED'")
    List<Long> findSolvedProblemIdsByUserId(@Param("userId") Long userId);
}
