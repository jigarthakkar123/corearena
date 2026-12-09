package com.codearena.controller;

import com.codearena.dto.ContestDtos.*;
import com.codearena.model.entity.Contest;
import com.codearena.model.entity.ContestProblem;
import com.codearena.model.entity.Submission;
import com.codearena.model.enums.Verdict;
import com.codearena.repository.ContestRepository;
import com.codearena.repository.SubmissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/contests")
public class ContestController {

    private final ContestRepository contestRepository;
    private final SubmissionRepository submissionRepository;

    public ContestController(ContestRepository contestRepository, SubmissionRepository submissionRepository) {
        this.contestRepository = contestRepository;
        this.submissionRepository = submissionRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ContestSummaryDto> listContests() {
        return contestRepository.findAllByOrderByStartTimeDesc().stream()
                .map(c -> new ContestSummaryDto(
                        c.getId(),
                        c.getTitle(),
                        c.getDescription(),
                        c.getStartTime(),
                        c.getEndTime(),
                        computeStatus(c),
                        c.getContestProblems().size()
                ))
                .toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ContestDetailDto getContest(@PathVariable Long id) {
        Contest c = contestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contest not found"));

        List<ContestProblemDto> problems = c.getContestProblems().stream()
                .map(cp -> new ContestProblemDto(
                        cp.getProblem().getId(),
                        cp.getProblem().getTitle(),
                        cp.getProblem().getSlug(),
                        cp.getProblem().getDifficulty(),
                        cp.getPoints(),
                        cp.getOrderIndex()
                ))
                .toList();

        return new ContestDetailDto(
                c.getId(),
                c.getTitle(),
                c.getDescription(),
                c.getStartTime(),
                c.getEndTime(),
                computeStatus(c),
                problems
        );
    }

    @GetMapping("/{id}/standings")
    @Transactional(readOnly = true)
    public List<StandingRowDto> getStandings(@PathVariable Long id) {
        Contest contest = contestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contest not found"));

        Map<Long, Integer> problemPoints = new HashMap<>();
        for (ContestProblem cp : contest.getContestProblems()) {
            problemPoints.put(cp.getProblem().getId(), cp.getPoints());
        }

        List<Submission> submissions = submissionRepository.findByContestIdOrderByCreatedAtAsc(id);

        // username -> problemId -> solved? / wrong attempts
        Map<String, Map<Long, Boolean>> solvedMap = new HashMap<>();
        Map<String, Map<Long, Integer>> wrongCountMap = new HashMap<>();
        Map<String, Integer> scoreMap = new HashMap<>();
        Map<String, Long> penaltyMap = new HashMap<>();

        for (Submission s : submissions) {
            if (s.getVerdict() == null) continue;
            String username = s.getUser().getUsername();
            Long pid = s.getProblem().getId();

            solvedMap.putIfAbsent(username, new HashMap<>());
            wrongCountMap.putIfAbsent(username, new HashMap<>());
            scoreMap.putIfAbsent(username, 0);
            penaltyMap.putIfAbsent(username, 0L);

            if (Boolean.TRUE.equals(solvedMap.get(username).get(pid))) {
                continue;
            }

            if (s.getVerdict() == Verdict.ACCEPTED) {
                solvedMap.get(username).put(pid, true);
                int pts = problemPoints.getOrDefault(pid, 100);
                scoreMap.put(username, scoreMap.get(username) + pts);

                long minutesFromStart = Math.max(0, Duration.between(contest.getStartTime(), s.getCreatedAt()).toMinutes());
                int wrongBefore = wrongCountMap.get(username).getOrDefault(pid, 0);
                penaltyMap.put(username, penaltyMap.get(username) + minutesFromStart + (wrongBefore * 10L));
            } else {
                wrongCountMap.get(username).put(pid, wrongCountMap.get(username).getOrDefault(pid, 0) + 1);
            }
        }

        List<StandingRowDto> rows = new ArrayList<>();
        for (String username : scoreMap.keySet()) {
            int solvedCount = (int) solvedMap.get(username).values().stream().filter(Boolean::booleanValue).count();
            rows.add(new StandingRowDto(0, username, scoreMap.get(username), solvedCount, penaltyMap.get(username)));
        }

        rows.sort(Comparator.comparingInt(StandingRowDto::totalScore).reversed()
                .thenComparingLong(StandingRowDto::totalPenaltyMinutes));

        List<StandingRowDto> ranked = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StandingRowDto r = rows.get(i);
            ranked.add(new StandingRowDto(i + 1, r.username(), r.totalScore(), r.solvedCount(), r.totalPenaltyMinutes()));
        }
        return ranked;
    }

    private String computeStatus(Contest c) {
        Instant now = Instant.now();
        if (now.isBefore(c.getStartTime())) return "UPCOMING";
        if (now.isAfter(c.getEndTime())) return "ENDED";
        return "ACTIVE";
    }
}
