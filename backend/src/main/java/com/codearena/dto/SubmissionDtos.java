package com.codearena.dto;

import com.codearena.model.enums.Language;
import com.codearena.model.enums.SubmissionStatus;
import com.codearena.model.enums.Verdict;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class SubmissionDtos {
    private SubmissionDtos() {}

    public record SubmitRequest(
            @NotNull Long problemId,
            Long contestId,
            @NotNull Language language,
            @NotBlank String sourceCode
    ) {}

    public record RunSampleRequest(
            @NotNull Long problemId,
            @NotNull Language language,
            @NotBlank String sourceCode
    ) {}

    public record SubmissionResponse(
            Long id,
            Long problemId,
            String problemTitle,
            String problemSlug,
            Long contestId,
            String username,
            Language language,
            String sourceCode,
            SubmissionStatus status,
            Verdict verdict,
            int passedCases,
            int totalCases,
            Long executionTimeMs,
            String compilerOutput,
            Integer qualityScore,
            String qualityReport,
            Instant createdAt
    ) {}
}
