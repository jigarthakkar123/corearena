package com.codearena.service;

import com.codearena.dto.SubmissionDtos.SubmissionResponse;
import com.codearena.model.entity.Submission;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SubmissionStreamService {

    private final Map<String, List<SseEmitter>> userEmitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String username) {
        SseEmitter emitter = new SseEmitter(0L); // no timeout; client reconnects automatically
        userEmitters.computeIfAbsent(username, k -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(username, emitter));
        emitter.onTimeout(() -> removeEmitter(username, emitter));
        emitter.onError(e -> removeEmitter(username, emitter));

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException ignored) {
            removeEmitter(username, emitter);
        }
        return emitter;
    }

    public void publish(Submission s) {
        if (s == null || s.getUser() == null) return;
        String username = s.getUser().getUsername();
        List<SseEmitter> emitters = userEmitters.get(username);
        if (emitters == null || emitters.isEmpty()) return;

        SubmissionResponse payload = toResponse(s);
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("submission").data(payload));
            } catch (IOException e) {
                removeEmitter(username, emitter);
            }
        }
    }

    public static SubmissionResponse toResponse(Submission s) {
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

    private void removeEmitter(String username, SseEmitter emitter) {
        List<SseEmitter> list = userEmitters.get(username);
        if (list != null) {
            list.remove(emitter);
        }
    }
}
