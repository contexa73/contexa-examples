package io.contexa.contexaexampledocuments.history;

import io.contexa.contexacommon.enums.ZeroTrustAction;
import io.contexa.contexacore.autonomous.repository.ZeroTrustActionRepository;
import io.contexa.contexacore.autonomous.repository.ZeroTrustSubject;
import io.contexa.contexacore.autonomous.utils.SessionFingerprintUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The decision in force for each account, as Contexa holds it, and the changes a person made to it. */
@Component
public class DecisionStates {

    /** What a person changed: the reset of the example, a completed step-up, or an administrator's release. */
    public enum Change { RESET, VERIFIED, RELEASED }

    public record ChangeMark(Change type, Instant at) {
    }

    private static final int KEPT = 50;

    private final ZeroTrustActionRepository actions;
    private final Map<String, ZeroTrustAction> lastSeen = new ConcurrentHashMap<>();
    private final Map<String, Deque<ChangeMark>> changes = new ConcurrentHashMap<>();

    DecisionStates(ZeroTrustActionRepository actions) {
        this.actions = actions;
    }

    /** The decision in force for the account in the session of this request. */
    public ZeroTrustAction of(String accountId, HttpServletRequest request) {
        ZeroTrustAction now = ZeroTrustSubject.person(accountId)
                .currentAction(actions, SessionFingerprintUtil.generateContextBindingHash(request));
        ZeroTrustAction before = lastSeen.put(accountId, now);
        if (before == ZeroTrustAction.BLOCK && now != ZeroTrustAction.BLOCK) {
            mark(accountId, Change.RELEASED);
        } else if (before == ZeroTrustAction.CHALLENGE && now == ZeroTrustAction.ALLOW) {
            mark(accountId, Change.VERIFIED);
        }
        return now;
    }

    public void reset(String accountId) {
        lastSeen.remove(accountId);
        mark(accountId, Change.RESET);
    }

    public List<ChangeMark> changes(String accountId) {
        Deque<ChangeMark> own = changes.get(accountId);
        if (own == null) {
            return List.of();
        }
        synchronized (own) {
            return List.copyOf(own);
        }
    }

    private void mark(String accountId, Change type) {
        Deque<ChangeMark> own = changes.computeIfAbsent(accountId, id -> new ArrayDeque<>());
        synchronized (own) {
            own.addFirst(new ChangeMark(type, Instant.now()));
            if (own.size() > KEPT) {
                own.removeLast();
            }
        }
    }
}
