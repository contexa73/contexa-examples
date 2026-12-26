package io.contexa.contexaexampledocuments.history;

import io.contexa.contexacore.autonomous.event.LlmAnalysisEventObserver;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Records the analyses Contexa reports, by request, so that a screen can show when the model decided and why. Any
 * bean of {@link LlmAnalysisEventObserver} is called for every analysis; this one only listens.
 */
@Component
public class DecisionLog implements LlmAnalysisEventObserver {

    /**
     * @param action       the decision, or null while the model works
     * @param secondLayer  whether the first analysis was not sure and the second one took over (ESCALATE)
     * @param reason       the reason the model wrote
     */
    public record Decision(String userId, Instant startedAt, Instant decidedAt, String action, boolean secondLayer,
                           String reason, String error) {

        public boolean running() {
            return decidedAt == null;
        }
    }

    private static final int KEPT = 2_000;
    /** An analysis that never reported its end is not shown as running for ever. */
    private static final Duration LONGEST = Duration.ofMinutes(5);

    private final Map<String, Decision> decisions = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Decision> eldest) {
            return size() > KEPT;
        }
    });

    @Override
    public void onLayer1Start(String userId, String requestPath, Map<String, Object> metadata) {
        update(metadata, before -> new Decision(userId, Instant.now(), null, null, false, null, null));
    }

    @Override
    public void onLayer2Start(String userId, String requestPath, String reason, Map<String, Object> metadata) {
        update(metadata, before -> new Decision(userId, start(before), null, null, true, reasonOf(before), null));
    }

    @Override
    public void onLayer1Complete(String userId, String action, Double riskScore, Double confidence, String reasoning,
                                 String mitre, Long elapsedMs, Map<String, Object> metadata) {
        update(metadata, before -> new Decision(userId, start(before), null, null, false, reasoning, null));
    }

    @Override
    public void onLayer2Complete(String userId, String action, Double riskScore, Double confidence, String reasoning,
                                 String mitre, Long elapsedMs, Map<String, Object> metadata) {
        update(metadata, before -> new Decision(userId, start(before), null, null, true, reasoning, null));
    }

    @Override
    public void onDecisionApplied(String userId, String action, String layer, String requestPath,
                                  Map<String, Object> metadata) {
        update(metadata, before -> new Decision(userId, start(before), Instant.now(), action,
                before != null && before.secondLayer(), reasonOf(before), null));
    }

    @Override
    public void onError(String userId, String message, Map<String, Object> metadata) {
        update(metadata, before -> before != null && !before.running() ? before
                : new Decision(userId, start(before), Instant.now(), null, before != null && before.secondLayer(),
                        reasonOf(before), message));
    }

    /** The analysis of a request, or null when the request was answered without one. */
    public Decision of(String requestId) {
        return requestId == null ? null : decisions.get(requestId);
    }

    /** The analysis that runs for an account now, or null. */
    public Decision running(String userId) {
        Instant oldest = Instant.now().minus(LONGEST);
        List<Decision> all;
        synchronized (decisions) {
            all = new ArrayList<>(decisions.values());
        }
        for (Decision decision : all.reversed()) {
            if (decision.running() && userId.equals(decision.userId()) && decision.startedAt().isAfter(oldest)) {
                return decision;
            }
        }
        return null;
    }

    private void update(Map<String, Object> metadata, UnaryOperator<Decision> change) {
        Object requestId = metadata == null ? null : metadata.get("requestId");
        if (requestId != null) {
            decisions.compute(requestId.toString(), (id, before) -> change.apply(before));
        }
    }

    private static Instant start(Decision before) {
        return before == null ? Instant.now() : before.startedAt();
    }

    private static String reasonOf(Decision before) {
        return before == null ? null : before.reason();
    }
}
