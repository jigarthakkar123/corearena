package com.codearena.judge;

import com.codearena.model.enums.Verdict;
import java.util.List;

public record JudgeOutcome(
        Verdict verdict,
        int passedCases,
        int totalCases,
        long maxExecutionTimeMs,
        String compilerOutput,
        List<SampleCaseResult> sampleResults
) {
    public record SampleCaseResult(
            int index,
            String input,
            String expectedOutput,
            String actualOutput,
            Verdict verdict,
            long executionTimeMs
    ) {}
}
