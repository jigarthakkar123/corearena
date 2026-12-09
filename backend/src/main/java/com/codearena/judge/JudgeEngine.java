package com.codearena.judge;

import com.codearena.model.entity.TestCase;
import com.codearena.model.enums.Language;
import com.codearena.model.enums.Verdict;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Service
public class JudgeEngine {

    private final LanguageRuntimeRegistry runtimeRegistry;
    private final String judgeMode;
    private final String dockerImage;
    private final int maxOutputBytes;

    public JudgeEngine(
            LanguageRuntimeRegistry runtimeRegistry,
            @Value("${codearena.judge.mode:local}") String judgeMode,
            @Value("${codearena.judge.docker-image:codearena-judge:latest}") String dockerImage,
            @Value("${codearena.judge.max-output-bytes:65536}") int maxOutputBytes) {
        this.runtimeRegistry = runtimeRegistry;
        this.judgeMode = judgeMode;
        this.dockerImage = dockerImage;
        this.maxOutputBytes = maxOutputBytes;
    }

    public JudgeOutcome evaluate(
            Language language,
            String sourceCode,
            List<TestCase> testCases,
            int timeLimitMs,
            int memoryLimitMb,
            boolean collectDetails) {

        if (testCases == null || testCases.isEmpty()) {
            return new JudgeOutcome(Verdict.SYSTEM_ERROR, 0, 0, 0, "No test cases configured for this problem.", List.of());
        }

        if ("local".equalsIgnoreCase(judgeMode) && !runtimeRegistry.isAvailable(language)) {
            return new JudgeOutcome(
                    Verdict.SYSTEM_ERROR,
                    0,
                    testCases.size(),
                    0,
                    language.getDisplayName() + " runtime is not installed on the local judge host. Run via Docker Compose or install " + runtimeRegistry.getVersionHint(language) + ".",
                    List.of()
            );
        }

        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("codearena-judge-");
            runtimeRegistry.prepareWorkspace(language, workDir, sourceCode);

            List<String> compileCmd = runtimeRegistry.buildCompileCommand(language, workDir);
            if (!compileCmd.isEmpty()) {
                ProcessResult compileResult = executeCommand(
                        wrapForMode(compileCmd, workDir, memoryLimitMb),
                        workDir,
                        "",
                        15000
                );
                if (compileResult.timedOut() || compileResult.exitCode() != 0) {
                    String msg = compileResult.timedOut() ? "Compilation timed out." : compileResult.combinedOutput();
                    return new JudgeOutcome(Verdict.COMPILATION_ERROR, 0, testCases.size(), 0, truncate(msg, 4000), List.of());
                }
            }

            List<String> runCmd = runtimeRegistry.buildRunCommand(language, workDir, memoryLimitMb);
            int passed = 0;
            long maxTimeMs = 0;
            Verdict overallVerdict = Verdict.ACCEPTED;
            String errorOutput = null;
            List<JudgeOutcome.SampleCaseResult> sampleResults = new ArrayList<>();

            for (int i = 0; i < testCases.size(); i++) {
                TestCase tc = testCases.get(i);
                ProcessResult runResult = executeCommand(
                        wrapForMode(runCmd, workDir, memoryLimitMb),
                        workDir,
                        tc.getInputData(),
                        timeLimitMs
                );

                maxTimeMs = Math.max(maxTimeMs, runResult.elapsedMs());
                Verdict caseVerdict;
                String actualOut = normalizeOutput(runResult.stdout());
                String expectedOut = normalizeOutput(tc.getExpectedOutput());

                if (runResult.timedOut()) {
                    caseVerdict = Verdict.TIME_LIMIT_EXCEEDED;
                } else if (runResult.exitCode() != 0) {
                    caseVerdict = Verdict.RUNTIME_ERROR;
                    if (errorOutput == null) {
                        errorOutput = truncate(runResult.stderr().isBlank() ? runResult.stdout() : runResult.stderr(), 2000);
                    }
                } else if (actualOut.equals(expectedOut)) {
                    caseVerdict = Verdict.ACCEPTED;
                    passed++;
                } else {
                    caseVerdict = Verdict.WRONG_ANSWER;
                }

                if (overallVerdict == Verdict.ACCEPTED && caseVerdict != Verdict.ACCEPTED) {
                    overallVerdict = caseVerdict;
                }

                if (collectDetails) {
                    sampleResults.add(new JudgeOutcome.SampleCaseResult(
                            i + 1,
                            tc.getInputData(),
                            expectedOut,
                            actualOut.isEmpty() && !runResult.stderr().isBlank() ? runResult.stderr() : actualOut,
                            caseVerdict,
                            runResult.elapsedMs()
                    ));
                } else if (caseVerdict != Verdict.ACCEPTED) {
                    // Fail fast on hidden submissions after recording first failing verdict
                    break;
                }
            }

            return new JudgeOutcome(overallVerdict, passed, testCases.size(), maxTimeMs, errorOutput, sampleResults);
        } catch (Exception e) {
            return new JudgeOutcome(Verdict.SYSTEM_ERROR, 0, testCases.size(), 0, "Judge internal error: " + e.getMessage(), List.of());
        } finally {
            cleanupDirectory(workDir);
        }
    }

    private List<String> wrapForMode(List<String> cmd, Path workDir, int memoryLimitMb) {
        if (!"docker".equalsIgnoreCase(judgeMode)) {
            return cmd;
        }
        List<String> dockerCmd = new ArrayList<>();
        dockerCmd.add("docker");
        dockerCmd.add("run");
        dockerCmd.add("--rm");
        dockerCmd.add("-i");
        dockerCmd.add("--network=none");
        dockerCmd.add("--cpus=0.5");
        dockerCmd.add("--memory=" + memoryLimitMb + "m");
        dockerCmd.add("--pids-limit=64");
        dockerCmd.add("-v");
        dockerCmd.add(workDir.toAbsolutePath() + ":/workspace");
        dockerCmd.add("-w");
        dockerCmd.add("/workspace");
        dockerCmd.add(dockerImage);
        dockerCmd.addAll(cmd);
        return dockerCmd;
    }

    private ProcessResult executeCommand(List<String> command, Path workDir, String stdinData, long timeoutMs) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workDir.toFile());

        long start = System.nanoTime();
        Process process = pb.start();

        if (stdinData != null && !stdinData.isEmpty()) {
            try (OutputStream os = process.getOutputStream()) {
                os.write(stdinData.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
        } else {
            process.getOutputStream().close();
        }

        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();

        Thread outThread = Thread.ofVirtual().start(() -> readBounded(process.getInputStream(), stdout));
        Thread errThread = Thread.ofVirtual().start(() -> readBounded(process.getErrorStream(), stderr));

        boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        if (!finished) {
            process.destroyForcibly();
            process.waitFor(2, TimeUnit.SECONDS);
            outThread.join(500);
            errThread.join(500);
            return new ProcessResult(-1, true, stdout.toString(), stderr.toString(), elapsedMs);
        }

        outThread.join(1000);
        errThread.join(1000);
        return new ProcessResult(process.exitValue(), false, stdout.toString(), stderr.toString(), elapsedMs);
    }

    private void readBounded(InputStream is, StringBuilder target) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            char[] buffer = new char[1024];
            int total = 0;
            int read;
            while ((read = reader.read(buffer)) != -1) {
                if (total < maxOutputBytes) {
                    int toAppend = Math.min(read, maxOutputBytes - total);
                    target.append(buffer, 0, toAppend);
                    total += toAppend;
                }
            }
        } catch (IOException ignored) {
        }
    }

    private String normalizeOutput(String raw) {
        if (raw == null) return "";
        String[] lines = raw.replace("\r\n", "\n").split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line.stripTrailing()).append("\n");
        }
        return sb.toString().trim();
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "\n...[truncated]";
    }

    private void cleanupDirectory(Path dir) {
        if (dir == null || !Files.exists(dir)) return;
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private record ProcessResult(int exitCode, boolean timedOut, String stdout, String stderr, long elapsedMs) {
        String combinedOutput() {
            return (stderr == null || stderr.isBlank()) ? stdout : stderr + (stdout.isBlank() ? "" : "\n" + stdout);
        }
    }
}
