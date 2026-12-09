package com.codearena.service;

import com.codearena.judge.JudgeEngine;
import com.codearena.judge.JudgeOutcome;
import com.codearena.model.entity.*;
import com.codearena.model.enums.Language;
import com.codearena.model.enums.SubmissionStatus;
import com.codearena.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final ContestRepository contestRepository;
    private final UserRepository userRepository;
    private final SubmissionWorkerService workerService;
    private final JudgeEngine judgeEngine;
    private final SubmissionStreamService streamService;

    public SubmissionService(
            SubmissionRepository submissionRepository,
            ProblemRepository problemRepository,
            TestCaseRepository testCaseRepository,
            ContestRepository contestRepository,
            UserRepository userRepository,
            SubmissionWorkerService workerService,
            JudgeEngine judgeEngine,
            SubmissionStreamService streamService) {
        this.submissionRepository = submissionRepository;
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.contestRepository = contestRepository;
        this.userRepository = userRepository;
        this.workerService = workerService;
        this.judgeEngine = judgeEngine;
        this.streamService = streamService;
    }

    @Transactional
    public Submission submit(String username, Long problemId, Long contestId, Language language, String sourceCode) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Problem not found"));

        Contest contest = null;
        if (contestId != null) {
            contest = contestRepository.findById(contestId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contest not found"));
            Instant now = Instant.now();
            if (now.isBefore(contest.getStartTime()) || now.isAfter(contest.getEndTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contest is not currently active");
            }
        }

        List<TestCase> allCases = testCaseRepository.findByProblemIdOrderByOrderIndexAsc(problem.getId());

        Submission submission = new Submission();
        submission.setUser(user);
        submission.setProblem(problem);
        submission.setContest(contest);
        submission.setLanguage(language);
        submission.setSourceCode(sourceCode);
        submission.setStatus(SubmissionStatus.PENDING);
        submission.setTotalCases(allCases.size());

        Submission saved = submissionRepository.save(submission);
        streamService.publish(saved);
        workerService.evaluateSubmissionAsync(saved.getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public JudgeOutcome runSample(Long problemId, Language language, String sourceCode) {
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Problem not found"));
        List<TestCase> sampleCases = testCaseRepository.findByProblemIdAndIsSampleTrueOrderByOrderIndexAsc(problem.getId());
        if (sampleCases.isEmpty()) {
            sampleCases = testCaseRepository.findByProblemIdOrderByOrderIndexAsc(problem.getId())
                    .stream().limit(2).toList();
        }
        return judgeEngine.evaluate(
                language,
                sourceCode,
                sampleCases,
                problem.getTimeLimitMs(),
                problem.getMemoryLimitMb(),
                true
        );
    }
}
