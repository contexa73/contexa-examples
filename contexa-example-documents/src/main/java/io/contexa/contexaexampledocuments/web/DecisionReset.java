package io.contexa.contexaexampledocuments.web;

import io.contexa.contexacore.autonomous.baseline.store.BaselineDataStore;
import io.contexa.contexacore.autonomous.blocking.BlockingSignalBroadcaster;
import io.contexa.contexacore.autonomous.repository.ZeroTrustActionRepository;
import io.contexa.contexacore.autonomous.service.UserStatePurgeContributor;
import io.contexa.contexacore.autonomous.store.BlockMfaStateStore;
import io.contexa.contexacore.autonomous.store.SecurityContextDataStore;
import io.contexa.contexacore.autonomous.utils.ZeroTrustUserKey;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Starts a scenario again: removes the decisions of an account and what Contexa learned from its requests, and goes on
 * in a new session. Its sign-in, delegations and business records stay. It never lifts a block: an administrator does
 * that in the console ({@code /contexa/admin}), where it is recorded who did it and why.
 */
@Component
class DecisionReset {

    private static final String AGENT_RECORDS = "agent-request-state";
    private static final List<String> KEPT_ATTRIBUTES = List.of(
            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
            HttpSessionCsrfTokenRepository.class.getName().concat(".CSRF_TOKEN"));

    private final ZeroTrustActionRepository actions;
    private final BlockingSignalBroadcaster signals;
    private final BlockMfaStateStore stepUps;
    private final BaselineDataStore baselines;
    private final SecurityContextDataStore contexts;
    private final VectorStore pastRecords;
    private final List<UserStatePurgeContributor> agentRecords;

    DecisionReset(ZeroTrustActionRepository actions, BlockingSignalBroadcaster signals, BlockMfaStateStore stepUps,
                  BaselineDataStore baselines, SecurityContextDataStore contexts,
                  @Qualifier("contexaVectorStore") VectorStore pastRecords,
                  List<UserStatePurgeContributor> records) {
        this.actions = actions;
        this.signals = signals;
        this.stepUps = stepUps;
        this.baselines = baselines;
        this.contexts = contexts;
        this.pastRecords = pastRecords;
        this.agentRecords = records.stream().filter(record -> AGENT_RECORDS.equals(record.name())).toList();
    }

    void reset(String accountId, HttpServletRequest request) {
        String key = ZeroTrustUserKey.person(accountId);
        actions.removeAllUserData(key);
        signals.registerUnblock(key);
        stepUps.clearUser(key);
        baselines.deleteUserBaseline(accountId);
        contexts.deleteUserData(accountId);
        pastRecords.delete(new FilterExpressionBuilder().eq("userId", accountId).build());
        startNewSession(request);
    }

    /** The same for the agents that act for the account. */
    void resetAgents(String accountId) {
        actions.removeAllAgentData(ZeroTrustUserKey.person(accountId));
        agentRecords.forEach(record -> record.purge(accountId));
    }

    /**
     * Contexa follows a session through a change of its id, so the requests so far would stay with it. The sign-in goes
     * on in a session of its own, with the token the open page sends its requests with.
     */
    private static void startNewSession(HttpServletRequest request) {
        HttpSession before = request.getSession();
        Map<String, Object> kept = new LinkedHashMap<>();
        for (String name : KEPT_ATTRIBUTES) {
            kept.put(name, before.getAttribute(name));
        }
        before.invalidate();
        HttpSession after = request.getSession(true);
        kept.forEach(after::setAttribute);
    }
}
