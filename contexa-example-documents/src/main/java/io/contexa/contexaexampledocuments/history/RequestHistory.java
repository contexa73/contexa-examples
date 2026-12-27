package io.contexa.contexaexampledocuments.history;

import io.contexa.contexaexampledocuments.control.ControlMode;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** The download requests of each account, newest first, kept in memory for the screens of this example. */
@Component
public class RequestHistory {

    private static final int KEPT = 300;

    private final Map<String, Deque<RequestEntry>> entries = new ConcurrentHashMap<>();
    private final Map<String, Instant> resets = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    RequestEntry open(String accountId, Integer documentNo, String projectKey, String groupKey, ControlMode control) {
        RequestEntry entry = new RequestEntry(sequence.incrementAndGet(), documentNo, projectKey, groupKey, control);
        Deque<RequestEntry> own = entries.computeIfAbsent(accountId, id -> new ArrayDeque<>());
        synchronized (own) {
            own.addFirst(entry);
            if (own.size() > KEPT) {
                own.removeLast();
            }
        }
        return entry;
    }

    public List<RequestEntry> of(String accountId) {
        Deque<RequestEntry> own = entries.get(accountId);
        if (own == null) {
            return List.of();
        }
        synchronized (own) {
            return List.copyOf(own);
        }
    }

    /** Starts a new count for the account; the earlier requests stay in the history. */
    public void reset(String accountId) {
        resets.put(accountId, Instant.now());
    }

    public Instant resetAt(String accountId) {
        return resets.get(accountId);
    }

    /** The downloads delivered under a control since a moment, or since the last reset when that came later. */
    public long deliveredSince(String accountId, ControlMode control, Instant since) {
        Instant reset = resets.get(accountId);
        Instant from = reset != null && reset.isAfter(since) ? reset : since;
        return of(accountId).stream()
                .filter(entry -> entry.control() == control && entry.delivered() && entry.startedAt().isAfter(from))
                .count();
    }
}
