package com.codearena.dto;

import com.codearena.model.enums.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public final class ContestDtos {
    private ContestDtos() {}

    public record ContestProblemDto(
            Long problemId,
            String title,
            String slug,
            Difficulty difficulty,
            int points,
            int orderIndex
    ) {}

    public record ContestSummaryDto(
            Long id,
            String title,
            String description,
            Instant startTime,
            Instant endTime,
            String status, // UPCOMING, ACTIVE, ENDED
            int problemCount
    ) {}

    public record ContestDetailDto(
            Long id,
            String title,
            String description,
            Instant startTime,
            Instant endTime,
            String status,
            List<ContestProblemDto> problems
    ) {}

    public record StandingRowDto(
            int rank,
            String username,
            int totalScore,
            int solvedCount,
            long totalPenaltyMinutes
    ) {}

    public record CreateContestRequest(
            @NotBlank String title,
            String description,
            @NotNull Instant startTime,
            @NotNull Instant endTime,
            List<ContestProblemItem> problems
    ) {}

    public record ContestProblemItem(
            @NotNull Long problemId,
            int points
    ) {}
}
