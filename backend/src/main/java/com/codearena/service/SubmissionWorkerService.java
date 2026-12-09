package com.codearena.service;

import com.codearena.judge.CodeQualityAnalyzer;
import com.codearena.judge.JudgeEngine;
import com.codearena.judge.JudgeOutcome;
import com.codearena.model.entity.Problem;
import com.codearena.model.entity.Submission;
import com.codearena.model.entity.TestCase;
import com.codearena.model.enums.SubmissionStatus;
import com.codearena.model.enums.Verdict;
import com.codearena.repository.SubmissionRepository;
import com.codearena.repository.TestCaseRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SubmissionWorkerService {

    private final SubmissionRepository submissionRepository;
    private final TestCaseRepository testCaseRepository;
    private final JudgeEngine judgeEngine;
    private final CodeQualityAnalyzer qualityAnalyzer;
    private final SubmissionStreamService streamService;

    public SubmissionWorkerService(
            SubmissionRepository submissionRepository,
            TestCaseRepository testCaseRepository,
            JudgeEngine judgeEngine,
            CodeQualityAnalyzer qualityAnalyzer,
            SubmissionStreamService streamService) {
        this.submissionRepository = submissionRepository;
        this.testCaseRepository = testCaseRepository;
        this.judgeEngine = judgeEngine;
        this.qualityAnalyzer = qualityAnalyzer;
        this.streamService = streamService;
    }

    @Async("judgeExecutor")
    public void evaluateSubmissionAsync(Long submissionId) {
        Submission submission = submissionRepository.findByIdWithProblem(submissionId).orElse(null);
        if (submission == null) {
            return;
        }

        try {
            submission.setStatus(SubmissionStatus.RUNNING);
            submissionRepository.save(submission);
            streamService.publish(submission);

            Problem problem = submission.getProblem();
            List<TestCase> testCases = testCaseRepository.findByProblemIdOrderByOrderIndexAsc(problem.getId());

            JudgeOutcome outcome = judgeEngine.evaluate(
                    submission.getLanguage(),
                    submission.getSourceCode(),
                    testCases,
                    problem.getTimeLimitMs(),
                    problem.getMemoryLimitMb(),
                    false
            );

            CodeQualityAnalyzer.QualityResult quality = qualityAnalyzer.analyze(
                    submission.getLanguage(),
                    submission.getSourceCode(),
                    outcome,
                    problem.getTimeLimitMs()
            );

            submission.setStatus(SubmissionStatus.COMPLETED);
            submission.setVerdict(outcome.verdict());
            submission.setPassedCases(outcome.passedCases());
            submission.setTotalCases(outcome.totalCases());
            submission.setExecutionTimeMs(outcome.maxExecutionTimeMs());
            submission.setCompilerOutput(outcome.compilerOutput());
            submission.setQualityScore(quality.score());
            submission.setQualityReport(quality.reportJson());
            submissionRepository.save(submission);
            streamService.publish(submission);
        } catch (Exception e) {
            submission.setStatus(SubmissionStatus.FAILED);
            submission.setVerdict(Verdict.SYSTEM_ERROR);
            submission.setCompilerOutput("Worker execution failed: " + e.getMessage());
            submissionRepository.save(submission);
            streamService.publish(submission);
        }
    }
}
