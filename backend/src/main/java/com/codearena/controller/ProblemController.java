package com.codearena.controller;

import com.codearena.dto.ProblemDtos.*;
import com.codearena.model.entity.Problem;
import com.codearena.model.entity.ProblemTemplate;
import com.codearena.model.entity.User;
import com.codearena.model.enums.Difficulty;
import com.codearena.model.enums.Language;
import com.codearena.repository.ProblemRepository;
import com.codearena.repository.SubmissionRepository;
import com.codearena.repository.TestCaseRepository;
import com.codearena.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/problems")
public class ProblemController {

    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;

    public ProblemController(
            ProblemRepository problemRepository,
            TestCaseRepository testCaseRepository,
            SubmissionRepository submissionRepository,
            UserRepository userRepository) {
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ProblemListItem> listProblems(
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String search,
            Authentication authentication) {

        Set<Long> solvedIds = resolveSolvedIds(authentication);
        List<Problem> base = (difficulty != null)
                ? problemRepository.findByDifficultyOrderByIdAsc(difficulty)
                : problemRepository.findAllByOrderByIdAsc();

        String q = (search == null) ? "" : search.trim().toLowerCase();
        return base.stream()
                .filter(p -> q.isEmpty()
                        || p.getTitle().toLowerCase().contains(q)
                        || (p.getTags() != null && p.getTags().toLowerCase().contains(q)))
                .map(p -> new ProblemListItem(
                        p.getId(),
                        p.getTitle(),
                        p.getSlug(),
                        p.getDifficulty(),
                        p.getTags(),
                        p.getTimeLimitMs(),
                        p.getMemoryLimitMb(),
                        solvedIds.contains(p.getId())
                ))
                .toList();
    }

    @GetMapping("/{slug}")
    @Transactional(readOnly = true)
    public ProblemDetailDto getProblem(@PathVariable String slug, Authentication authentication) {
        Problem p = problemRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Problem not found"));

        Set<Long> solvedIds = resolveSolvedIds(authentication);

        List<SampleCaseDto> samples = testCaseRepository.findByProblemIdAndIsSampleTrueOrderByOrderIndexAsc(p.getId())
                .stream()
                .map(tc -> new SampleCaseDto(tc.getId(), tc.getInputData(), tc.getExpectedOutput(), tc.getOrderIndex()))
                .toList();

        Map<Language, String> templates = new EnumMap<>(Language.class);
        for (ProblemTemplate tpl : p.getTemplates()) {
            templates.put(tpl.getLanguage(), tpl.getStarterCode());
        }

        return new ProblemDetailDto(
                p.getId(),
                p.getTitle(),
                p.getSlug(),
                p.getDifficulty(),
                p.getDescription(),
                p.getConstraints(),
                p.getInputFormat(),
                p.getOutputFormat(),
                p.getTags(),
                p.getTimeLimitMs(),
                p.getMemoryLimitMb(),
                samples,
                templates,
                solvedIds.contains(p.getId())
        );
    }

    private Set<Long> resolveSolvedIds(Authentication authentication) {
        if (authentication == null) return Set.of();
        return userRepository.findByUsername(authentication.getName())
                .map(User::getId)
                .map(submissionRepository::findSolvedProblemIdsByUserId)
                .map(HashSet::new)
                .orElseGet(HashSet::new);
    }
}
