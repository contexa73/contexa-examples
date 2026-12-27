package io.contexa.example.connector.github;

import io.contexa.contexacore.autonomous.event.LlmAnalysisEventObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Comments on an issue when a decision stops someone, with the reason the model wrote. It names accounts and
 * requests: use an issue of a private repository.
 */
class DecisionNotice implements LlmAnalysisEventObserver, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(DecisionNotice.class);
    private static final int KEPT = 1_000;

    private final GitHubIssues issues;
    private final GitHubConnectorProperties properties;
    private final ExecutorService sender = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("github-notice").daemon().factory());
    /** The reason comes with the analysis and the action with its result: joined by the id of the request. */
    private final Map<Object, String> reasons = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Object, String> eldest) {
            return size() > KEPT;
        }
    });

    DecisionNotice(GitHubIssues issues, GitHubConnectorProperties properties) {
        this.issues = issues;
        this.properties = properties;
    }

    @Override
    public void onLayer1Complete(String userId, String action, Double riskScore, Double confidence, String reasoning,
                                 String mitre, Long elapsedMs, Map<String, Object> metadata) {
        keep(metadata, reasoning);
    }

    @Override
    public void onLayer2Complete(String userId, String action, Double riskScore, Double confidence, String reasoning,
                                 String mitre, Long elapsedMs, Map<String, Object> metadata) {
        keep(metadata, reasoning);
    }

    @Override
    public void onDecisionApplied(String userId, String action, String layer, String requestPath,
                                  Map<String, Object> metadata) {
        String reason = reasons.remove(metadata.getOrDefault("requestId", ""));
        if (properties.noticeActions().contains(action)) {
            sender.execute(() -> send(text(userId, action, requestPath, reason)));
        }
    }

    /** In a code block, so that nothing in it is read as Markdown, a link or the name of a GitHub user. */
    static String text(String userId, String action, String requestPath, String reason) {
        String facts = "Decision: " + action + "\nAccount:  " + userId + "\nRequest:  " + requestPath + "\nReason:   "
                + (reason == null ? "-" : reason);
        return "```text\n" + facts.replace("`", "'") + "\n```";
    }

    private void keep(Map<String, Object> metadata, String reasoning) {
        Object request = metadata.get("requestId");
        if (request != null && reasoning != null) {
            reasons.put(request, reasoning);
        }
    }

    private void send(String text) {
        try {
            issues.comment(properties.noticeIssue(), text);
        } catch (RuntimeException e) {
            log.warn("The decision was not sent to issue {} of {}: {}", properties.noticeIssue(), properties.repository(),
                    e.toString());
        }
    }

    @Override
    public void close() {
        sender.shutdown();
    }
}
