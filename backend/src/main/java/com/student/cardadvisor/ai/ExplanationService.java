package com.student.cardadvisor.ai;

import com.student.cardadvisor.recommendation.model.RecommendationResult;
import com.student.cardadvisor.recommendation.model.UserPreference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

/**
 * Adds an explanation to each ranked result. Explanation-only: it copies the ranked results and
 * changes only the explanation fields, so cardId, rank, score, and breakdown are never altered.
 * If the LLM fails or returns nothing, a deterministic explanation is used, so it is never blank.
 */
@Service
public class ExplanationService {

    static final String SAFETY_LINE = "Demo recommendation only, not financial advice.";
    static final String STATUS_OK = "OK";
    static final String STATUS_FALLBACK = "FALLBACK";
    static final long LLM_TIMEOUT_SECONDS = 10;

    private static final Logger log = LoggerFactory.getLogger(ExplanationService.class);

    private final ChatModel chatModel;
    private final ExplanationPromptFactory promptFactory;

    public ExplanationService(ChatModel chatModel, ExplanationPromptFactory promptFactory) {
        this.chatModel = chatModel;
        this.promptFactory = promptFactory;
    }

    public List<RecommendationResult> explain(UserPreference pref, List<RecommendationResult> ranked) {
        List<RecommendationResult> out = new ArrayList<>(ranked.size());
        for (RecommendationResult r : ranked) {
            out.add(withExplanation(pref, r));
        }
        return List.copyOf(out);
    }

    private RecommendationResult withExplanation(UserPreference pref, RecommendationResult r) {
        String text = null;
        try {
            // The provider SDK retries with backoff and can stall for minutes, so cap the wait.
            String prompt = promptFactory.build(pref, r);
            CompletableFuture<String> call = CompletableFuture.supplyAsync(() -> chatModel.call(prompt));
            try {
                text = normalize(call.get(LLM_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            } catch (TimeoutException ex) {
                call.cancel(true);
                log.warn("LLM explanation timed out for {} after {}s; using fallback", r.cardId(), LLM_TIMEOUT_SECONDS);
            }
            if (text == null) {
                log.warn("LLM returned an empty explanation for {}; using fallback", r.cardId());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            log.warn("LLM explanation failed for {}: {} {} | root cause: {}", r.cardId(),
                    cause.getClass().getName(), redact(cause.getMessage()), rootCauseSummary(cause));
        } catch (RuntimeException ex) {
            // Log the exception type and a redacted provider message. Never log the prompt or any key.
            log.warn("LLM explanation failed for {}: {} {} | root cause: {}", r.cardId(),
                    ex.getClass().getName(), redact(ex.getMessage()), rootCauseSummary(ex));
        }
        boolean fromLlm = text != null;
        String finalText = fromLlm ? text : fallbackText(r);
        return new RecommendationResult(r.cardId(), r.rank(), r.score(), r.eligibility(),
                r.breakdown(), r.reasons(), finalText, fromLlm ? STATUS_OK : STATUS_FALLBACK, r.card());
    }

    /** Deterministic explanation built from the plain-language reasons. Never blank. */
    static String fallbackText(RecommendationResult r) {
        return "Ranked #" + r.rank() + " with " + r.score() + " of 100 points. "
                + String.join(" ", r.reasons()) + " " + SAFETY_LINE;
    }

    /** Trims the text and makes sure the safety line is present. Returns null when empty. */
    static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        return text.contains(SAFETY_LINE) ? text : text + "\n" + SAFETY_LINE;
    }

    /** Class and message of the innermost cause, redacted. Provider wrappers often hide the real reason. */
    static String rootCauseSummary(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getClass().getName() + ": " + redact(cause.getMessage());
    }

    /** Removes anything that looks like an API key from a provider message and shortens it. */
    static String redact(String message) {
        if (message == null) {
            return "";
        }
        String cleaned = message
                .replaceAll("AIza[0-9A-Za-z_\\-]{10,}", "***")
                .replaceAll("sk-[A-Za-z0-9_\\-]{8,}", "***");
        return cleaned.length() > 300 ? cleaned.substring(0, 300) + "..." : cleaned;
    }
}
