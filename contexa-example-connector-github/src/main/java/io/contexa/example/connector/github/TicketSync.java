package io.contexa.example.connector.github;

import io.contexa.contexacore.autonomous.company.CompanyRecordKind;
import io.contexa.contexacore.autonomous.company.CompanyRecordSet;
import io.contexa.contexacore.autonomous.company.CompanyRecordSet.Ticket;
import io.contexa.contexacore.autonomous.company.CompanyRecordStore;
import io.contexa.contexacore.autonomous.company.CompanyRecordStore.StoredCompanyRecord;
import io.contexa.example.connector.github.GitHubIssues.Issue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Reads the issues again and again and keeps Contexa's tickets equal to them. */
class TicketSync implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(TicketSync.class);
    static final String SOURCE = "contexa-connector-github";

    private final GitHubIssues issues;
    private final TicketMapper mapper;
    private final CompanyRecordStore store;
    private final GitHubConnectorProperties properties;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("github-tickets").daemon().factory());

    TicketSync(GitHubIssues issues, TicketMapper mapper, CompanyRecordStore store, GitHubConnectorProperties properties) {
        this.issues = issues;
        this.mapper = mapper;
        this.store = store;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    void start() {
        Duration interval = properties.interval();
        timer.scheduleWithFixedDelay(this::syncOrKeep, 0, interval.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Puts the tickets of the issues, and removes those whose issue is gone. */
    void sync() {
        List<Ticket> tickets = issues.labeled(properties.label()).stream().flatMap(issue -> tickets(issue).stream()).toList();
        // TICKET as a source tells Contexa that tickets are looked up here, so "none found" is a fact as well.
        store.put(null, new CompanyRecordSet(null, List.of(CompanyRecordKind.TICKET.name()), null, null, tickets, null,
                null, null, null, null, null), SOURCE, Instant.now());
        Set<String> held = tickets.stream().map(Ticket::key).collect(Collectors.toSet());
        List<String> gone = store.list(null, CompanyRecordKind.TICKET, null, null, 1000).stream()
                .filter(stored -> SOURCE.equals(stored.ingestedBy()) && !held.contains(stored.key()))
                .map(StoredCompanyRecord::key).toList();
        if (!gone.isEmpty()) {
            store.delete(null, CompanyRecordKind.TICKET, gone);
        }
    }

    private List<Ticket> tickets(Issue issue) {
        return mapper.tickets(issue, issue.labeled(properties.approvedLabel())
                ? issues.labelAdded(issue.number(), properties.approvedLabel()) : null);
    }

    /** While GitHub does not answer, the tickets of the last answer stay; their period still ends them. */
    private void syncOrKeep() {
        try {
            sync();
        } catch (RuntimeException e) {
            log.warn("The issues of {} were not read; the tickets of the last answer stay: {}", properties.repository(),
                    e.toString());
        }
    }

    @Override
    public void close() {
        timer.shutdownNow();
    }
}
