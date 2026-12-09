package com.codearena.controller;

import com.codearena.judge.LanguageRuntimeRegistry;
import com.codearena.model.entity.User;
import com.codearena.model.enums.Language;
import com.codearena.model.enums.Verdict;
import com.codearena.repository.SubmissionRepository;
import com.codearena.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequestMapping("/api")
public class LeaderboardController {

    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;
    private final LanguageRuntimeRegistry runtimeRegistry;

    public LeaderboardController(
            UserRepository userRepository,
            SubmissionRepository submissionRepository,
            LanguageRuntimeRegistry runtimeRegistry) {
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.runtimeRegistry = runtimeRegistry;
    }

    public record LeaderboardEntry(
            int rank,
            String username,
            String fullName,
            long solvedCount,
            long acceptedSubmissions,
            long totalSubmissions,
            double acceptanceRate
    ) {}

    public record LanguageInfo(
            String id,
            String displayName,
            String monacoId,
            String fileName,
            String versionHint,
            boolean runtimeAvailable
    ) {}

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> getGlobalLeaderboard() {
        List<User> users = userRepository.findAll();
        List<LeaderboardEntry> entries = new ArrayList<>();

        for (User u : users) {
            long solved = submissionRepository.countDistinctSolvedProblemsByUserId(u.getId());
            long total = submissionRepository.countByUserId(u.getId());
            long accepted = submissionRepository.countByUserIdAndVerdict(u.getId(), Verdict.ACCEPTED);
            double rate = total == 0 ? 0.0 : Math.round((accepted * 1000.0) / total) / 10.0;
            entries.add(new LeaderboardEntry(0, u.getUsername(), u.getFullName(), solved, accepted, total, rate));
        }

        entries.sort(Comparator.comparingLong(LeaderboardEntry::solvedCount)
                .thenComparingDouble(LeaderboardEntry::acceptanceRate)
                .reversed());

        List<LeaderboardEntry> ranked = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardEntry e = entries.get(i);
            ranked.add(new LeaderboardEntry(i + 1, e.username(), e.fullName(), e.solvedCount(), e.acceptedSubmissions(), e.totalSubmissions(), e.acceptanceRate()));
        }
        return ranked;
    }

    @GetMapping("/languages")
    public List<LanguageInfo> getLanguages() {
        return Arrays.stream(Language.values())
                .map(l -> new LanguageInfo(
                        l.name(),
                        l.getDisplayName(),
                        l.getMonacoId(),
                        l.getFileName(),
                        runtimeRegistry.getVersionHint(l),
                        runtimeRegistry.isAvailable(l)
                ))
                .toList();
    }
}
