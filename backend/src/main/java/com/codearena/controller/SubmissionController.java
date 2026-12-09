package com.codearena.controller;

import com.codearena.dto.SubmissionDtos.*;
import com.codearena.judge.JudgeOutcome;
import com.codearena.model.entity.Submission;
import com.codearena.model.entity.User;
import com.codearena.model.enums.Role;
import com.codearena.repository.SubmissionRepository;
import com.codearena.repository.UserRepository;
import com.codearena.service.SubmissionService;
import com.codearena.service.SubmissionStreamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final SubmissionService submissionService;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final SubmissionStreamService streamService;

    public SubmissionController(
            SubmissionService submissionService,
            SubmissionRepository submissionRepository,
            UserRepository userRepository,
            SubmissionStreamService streamService) {
        this.submissionService = submissionService;
        this.submissionRepository = submissionRepository;
        this.userRepository = userRepository;
        this.streamService = streamService;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamMySubmissions(Authentication auth) {
        return streamService.subscribe(auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SubmissionResponse submit(@Valid @RequestBody SubmitRequest req, Authentication auth) {
        Submission sub = submissionService.submit(
                auth.getName(),
                req.problemId(),
                req.contestId(),
                req.language(),
                req.sourceCode()
        );
        return toResponse(sub);
    }

    @PostMapping("/run")
    public JudgeOutcome runSample(@Valid @RequestBody RunSampleRequest req) {
        return submissionService.runSample(req.problemId(), req.language(), req.sourceCode());
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public SubmissionResponse getSubmission(@PathVariable Long id, Authentication auth) {
        Submission sub = submissionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Submission not found"));

        User requester = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        if (!sub.getUser().getId().equals(requester.getId()) && requester.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to view this submission");
        }
        return toResponse(sub);
    }

    @GetMapping("/my")
    @Transactional(readOnly = true)
    public List<SubmissionResponse> mySubmissions(
            @RequestParam(required = false) Long problemId,
            Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        List<Submission> list = (problemId != null)
                ? submissionRepository.findByUserIdAndProblemIdOrderByCreatedAtDesc(user.getId(), problemId)
                : submissionRepository.findByUserIdOrderByCreatedAtDesc(user.getId());

        return list.stream().map(this::toResponse).toList();
    }

    private SubmissionResponse toResponse(Submission s) {
        return new SubmissionResponse(
                s.getId(),
                s.getProblem().getId(),
                s.getProblem().getTitle(),
                s.getProblem().getSlug(),
                s.getContest() != null ? s.getContest().getId() : null,
                s.getUser().getUsername(),
                s.getLanguage(),
                s.getSourceCode(),
                s.getStatus(),
                s.getVerdict(),
                s.getPassedCases(),
                s.getTotalCases(),
                s.getExecutionTimeMs(),
                s.getCompilerOutput(),
                s.getQualityScore(),
                s.getQualityReport(),
                s.getCreatedAt()
        );
    }
}
