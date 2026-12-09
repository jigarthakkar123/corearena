package com.codearena.controller;

import com.codearena.dto.ContestDtos.ContestProblemItem;
import com.codearena.dto.ContestDtos.CreateContestRequest;
import com.codearena.dto.ProblemDtos.CreateProblemRequest;
import com.codearena.dto.ProblemDtos.TestCaseInput;
import com.codearena.model.entity.*;
import com.codearena.model.enums.Language;
import com.codearena.repository.ContestRepository;
import com.codearena.repository.ProblemRepository;
import com.codearena.repository.SubmissionRepository;
import com.codearena.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final ProblemRepository problemRepository;
    private final ContestRepository contestRepository;
    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;

    public AdminController(
            ProblemRepository problemRepository,
            ContestRepository contestRepository,
            UserRepository userRepository,
            SubmissionRepository submissionRepository) {
        this.problemRepository = problemRepository;
        this.contestRepository = contestRepository;
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
    }

    @GetMapping("/stats")
    public Map<String, Long> getPlatformStats() {
        return Map.of(
                "totalUsers", userRepository.count(),
                "totalProblems", problemRepository.count(),
                "totalSubmissions", submissionRepository.count(),
                "totalContests", contestRepository.count()
        );
    }

    @PostMapping("/problems")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createProblem(@Valid @RequestBody CreateProblemRequest req) {
        String baseSlug = req.title().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        String slug = baseSlug;
        int suffix = 1;
        while (problemRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + suffix++;
        }

        Problem problem = new Problem();
        problem.setTitle(req.title().trim());
        problem.setSlug(slug);
        problem.setDifficulty(req.difficulty());
        problem.setDescription(req.description());
        problem.setConstraints(req.constraints());
        problem.setInputFormat(req.inputFormat());
        problem.setOutputFormat(req.outputFormat());
        problem.setTags(req.tags());
        if (req.timeLimitMs() != null) problem.setTimeLimitMs(req.timeLimitMs());
        if (req.memoryLimitMb() != null) problem.setMemoryLimitMb(req.memoryLimitMb());

        if (req.templates() != null) {
            for (Map.Entry<Language, String> entry : req.templates().entrySet()) {
                ProblemTemplate tpl = new ProblemTemplate();
                tpl.setProblem(problem);
                tpl.setLanguage(entry.getKey());
                tpl.setStarterCode(entry.getValue());
                problem.getTemplates().add(tpl);
            }
        }

        if (req.testCases() != null) {
            for (int i = 0; i < req.testCases().size(); i++) {
                TestCaseInput tcIn = req.testCases().get(i);
                TestCase tc = new TestCase();
                tc.setProblem(problem);
                tc.setInputData(tcIn.inputData());
                tc.setExpectedOutput(tcIn.expectedOutput());
                tc.setSample(tcIn.isSample());
                tc.setOrderIndex(i + 1);
                problem.getTestCases().add(tc);
            }
        }

        Problem saved = problemRepository.save(problem);
        return Map.of("id", saved.getId(), "slug", saved.getSlug(), "title", saved.getTitle());
    }

    @DeleteMapping("/problems/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProblem(@PathVariable Long id) {
        if (!problemRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Problem not found");
        }
        problemRepository.deleteById(id);
    }

    @PostMapping("/contests")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createContest(@Valid @RequestBody CreateContestRequest req, Authentication auth) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contest endTime must be after startTime");
        }
        User creator = userRepository.findByUsername(auth.getName()).orElse(null);

        Contest contest = new Contest();
        contest.setTitle(req.title().trim());
        contest.setDescription(req.description());
        contest.setStartTime(req.startTime());
        contest.setEndTime(req.endTime());
        contest.setCreatedBy(creator);

        if (req.problems() != null) {
            for (int i = 0; i < req.problems().size(); i++) {
                ContestProblemItem item = req.problems().get(i);
                Problem p = problemRepository.findById(item.problemId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Problem not found: " + item.problemId()));
                ContestProblem cp = new ContestProblem();
                cp.setContest(contest);
                cp.setProblem(p);
                cp.setPoints(item.points() > 0 ? item.points() : 100);
                cp.setOrderIndex(i + 1);
                contest.getContestProblems().add(cp);
            }
        }

        Contest saved = contestRepository.save(contest);
        return Map.of("id", saved.getId(), "title", saved.getTitle());
    }
}
