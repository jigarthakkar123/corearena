package com.codearena.judge;

import com.codearena.model.enums.Language;
import com.codearena.model.enums.Verdict;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CodeQualityAnalyzer {

    private final ObjectMapper objectMapper;

    public CodeQualityAnalyzer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public QualityResult analyze(Language language, String sourceCode, JudgeOutcome outcome, int timeLimitMs) {
        String code = sourceCode == null ? "" : sourceCode;
        String[] lines = code.replace("\r\n", "\n").split("\n", -1);

        // 1. Logic & Correctness (0 - 40)
        int logicScore;
        String logicNote;
        if (outcome.verdict() == Verdict.ACCEPTED) {
            logicScore = 40;
            logicNote = "All " + outcome.totalCases() + " test cases passed with accurate edge-case handling.";
        } else if (outcome.totalCases() > 0 && outcome.passedCases() > 0) {
            logicScore = (int) Math.round((outcome.passedCases() * 30.0) / outcome.totalCases());
            logicNote = "Passed " + outcome.passedCases() + "/" + outcome.totalCases() + " cases (" + outcome.verdict().name() + "). Review edge cases.";
        } else if (outcome.verdict() == Verdict.COMPILATION_ERROR) {
            logicScore = 0;
            logicNote = "Code failed to compile. Fix syntax/type errors before logic can be evaluated.";
        } else {
            logicScore = 5;
            logicNote = "0 test cases passed (" + outcome.verdict().name() + "). Revisit core algorithm logic.";
        }

        // 2. Efficiency & Performance (0 - 20)
        int efficiencyScore;
        String efficiencyNote;
        if (outcome.verdict() == Verdict.TIME_LIMIT_EXCEEDED) {
            efficiencyScore = 4;
            efficiencyNote = "Exceeded " + timeLimitMs + " ms time limit. Optimize time complexity (e.g., avoid nested loops or redundant work).";
        } else if (outcome.verdict() == Verdict.COMPILATION_ERROR || outcome.verdict() == Verdict.SYSTEM_ERROR) {
            efficiencyScore = 0;
            efficiencyNote = "Runtime performance could not be measured.";
        } else {
            long execMs = outcome.maxExecutionTimeMs();
            double ratio = timeLimitMs > 0 ? (double) execMs / timeLimitMs : 0.0;
            if (ratio <= 0.25) {
                efficiencyScore = 20;
                efficiencyNote = "Fast execution (" + execMs + " ms vs " + timeLimitMs + " ms limit).";
            } else if (ratio <= 0.6) {
                efficiencyScore = 16;
                efficiencyNote = "Good execution speed (" + execMs + " ms), well within the " + timeLimitMs + " ms budget.";
            } else {
                efficiencyScore = 11;
                efficiencyNote = "Execution (" + execMs + " ms) is approaching the time limit; consider algorithmic optimization.";
            }
        }

        // 3. Code Structure & Readability (0 - 20)
        int structureScore = 20;
        List<String> structureIssues = new ArrayList<>();

        int maxNesting = estimateMaxNesting(lines, language);
        if (maxNesting > 4) {
            structureScore -= 6;
            structureIssues.add("Deep nesting detected (depth " + maxNesting + "); extract helper functions or use early returns.");
        }

        long longLines = 0;
        int nonEmptyLines = 0;
        for (String line : lines) {
            if (!line.trim().isEmpty()) nonEmptyLines++;
            if (line.length() > 120) longLines++;
        }
        if (longLines > 0) {
            structureScore -= 4;
            structureIssues.add(longLines + " line(s) exceed 120 characters.");
        }
        if (nonEmptyLines < 4) {
            structureScore -= 5;
            structureIssues.add("Very minimal implementation; ensure clear structure.");
        }
        if (nonEmptyLines > 20 && !hasHelperFunction(code, language)) {
            structureScore -= 4;
            structureIssues.add("Consider splitting logic into focused helper functions/methods.");
        }
        structureScore = Math.max(0, structureScore);
        String structureNote = structureIssues.isEmpty()
                ? "Clean indentation, readable line lengths, and well-structured control flow."
                : String.join(" ", structureIssues);

        // 4. Coding Standards & Best Practices (0 - 20)
        int standardsScore = 20;
        List<String> standardIssues = new ArrayList<>();

        if (code.contains("TODO") || code.contains("Write your solution here")) {
            standardsScore -= 5;
            standardIssues.add("Remove leftover TODO / placeholder comments.");
        }
        if (Pattern.compile("catch\\s*\\([^)]*\\)\\s*\\{\\s*}").matcher(code).find()) {
            standardsScore -= 6;
            standardIssues.add("Avoid empty catch blocks that swallow exceptions.");
        }
        if (code.contains("System.exit") || code.contains("eval(") || code.contains("exec(")) {
            standardsScore -= 6;
            standardIssues.add("Avoid unsafe system/eval calls in algorithmic solutions.");
        }
        if (language == Language.JAVA && !code.contains("public class Main")) {
            standardsScore -= 4;
            standardIssues.add("Follow Java convention: entry class should be `public class Main`.");
        }
        if (hasInconsistentIndentation(lines)) {
            standardsScore -= 3;
            standardIssues.add("Mixed tabs and spaces detected; use consistent indentation.");
        }
        standardsScore = Math.max(0, standardsScore);
        String standardsNote = standardIssues.isEmpty()
                ? "Adheres to " + language.getDisplayName() + " coding conventions and clean practices."
                : String.join(" ", standardIssues);

        int totalScore = Math.max(0, Math.min(100, logicScore + efficiencyScore + structureScore + standardsScore));

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalScore", totalScore);
        report.put("categories", List.of(
                Map.of("name", "Logic & Correctness", "score", logicScore, "max", 40, "feedback", logicNote),
                Map.of("name", "Efficiency & Performance", "score", efficiencyScore, "max", 20, "feedback", efficiencyNote),
                Map.of("name", "Code Structure", "score", structureScore, "max", 20, "feedback", structureNote),
                Map.of("name", "Standards & Practices", "score", standardsScore, "max", 20, "feedback", standardsNote)
        ));

        try {
            return new QualityResult(totalScore, objectMapper.writeValueAsString(report));
        } catch (Exception e) {
            return new QualityResult(totalScore, "{}");
        }
    }

    private int estimateMaxNesting(String[] lines, Language language) {
        if (language == Language.PYTHON) {
            int maxIndent = 0;
            for (String line : lines) {
                if (line.trim().isEmpty() || line.trim().startsWith("#")) continue;
                int spaces = 0;
                for (char c : line.toCharArray()) {
                    if (c == ' ') spaces++;
                    else if (c == '\t') spaces += 4;
                    else break;
                }
                maxIndent = Math.max(maxIndent, spaces / 4);
            }
            return maxIndent;
        }
        int depth = 0, maxDepth = 0;
        for (String line : lines) {
            for (char c : line.toCharArray()) {
                if (c == '{') {
                    depth++;
                    maxDepth = Math.max(maxDepth, depth);
                } else if (c == '}') {
                    depth = Math.max(0, depth - 1);
                }
            }
        }
        return maxDepth;
    }

    private boolean hasHelperFunction(String code, Language language) {
        return switch (language) {
            case JAVA, CSHARP -> countMatches(code, "\\b(private|public|static)\\s+[\\w<>\\[\\]]+\\s+\\w+\\s*\\(") >= 2;
            case PYTHON -> countMatches(code, "(?m)^\\s*def\\s+\\w+\\s*\\(") >= 2;
            case NODEJS -> countMatches(code, "\\bfunction\\s+\\w+\\s*\\(|=>\\s*\\{") >= 1;
            case CPP -> countMatches(code, "\\b[\\w:<>]+\\s+\\w+\\s*\\([^;]*\\)\\s*\\{") >= 2;
            case PHP -> countMatches(code, "\\bfunction\\s+\\w+\\s*\\(") >= 1;
        };
    }

    private int countMatches(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    private boolean hasInconsistentIndentation(String[] lines) {
        boolean hasTab = false, hasSpace = false;
        for (String line : lines) {
            if (line.startsWith("\t")) hasTab = true;
            if (line.startsWith("  ")) hasSpace = true;
        }
        return hasTab && hasSpace;
    }

    public record QualityResult(int score, String reportJson) {}
}
