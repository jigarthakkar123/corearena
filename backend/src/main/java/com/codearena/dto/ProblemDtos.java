package com.codearena.dto;

import com.codearena.model.enums.Difficulty;
import com.codearena.model.enums.Language;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

public final class ProblemDtos {
    private ProblemDtos() {}

    public record SampleCaseDto(Long id, String inputData, String expectedOutput, int orderIndex) {}

    public record ProblemListItem(
            Long id,
            String title,
            String slug,
            Difficulty difficulty,
            String tags,
            int timeLimitMs,
            int memoryLimitMb,
            boolean solvedByMe
    ) {}

    public record ProblemDetailDto(
            Long id,
            String title,
            String slug,
            Difficulty difficulty,
            String description,
            String constraints,
            String inputFormat,
            String outputFormat,
            String tags,
            int timeLimitMs,
            int memoryLimitMb,
            List<SampleCaseDto> sampleCases,
            Map<Language, String> templates,
            boolean solvedByMe
    ) {}

    public record CreateProblemRequest(
            @NotBlank String title,
            @NotNull Difficulty difficulty,
            @NotBlank String description,
            String constraints,
            String inputFormat,
            String outputFormat,
            String tags,
            Integer timeLimitMs,
            Integer memoryLimitMb,
            Map<Language, String> templates,
            List<TestCaseInput> testCases
    ) {}

    public record TestCaseInput(
            @NotBlank String inputData,
            @NotBlank String expectedOutput,
            boolean isSample
    ) {}
}
