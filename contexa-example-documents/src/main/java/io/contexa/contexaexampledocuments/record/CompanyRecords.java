package io.contexa.contexaexampledocuments.record;

import io.contexa.contexacore.autonomous.company.CompanyRecordKind;
import io.contexa.contexacore.autonomous.company.CompanyRecordSet;
import io.contexa.contexacore.autonomous.company.CompanyRecordStore;
import io.contexa.contexaexampledocuments.account.AccountRepository;
import io.contexa.contexaexampledocuments.document.DocumentDelivered;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Hands this application's business records to Contexa: who is assigned to which project, what was approved, and the
 * company's rules for its documents. Contexa compares each request with them before it asks the model, so the
 * model decides on the company's facts and not on the URL alone.
 */
@Service
public class CompanyRecords {

    private static final String SOURCE = "contexa-example-documents";

    private final CompanyRecordStore store;
    private final RecordRepository records;
    private final AccountRepository accounts;
    private final boolean ticketsConnected;

    CompanyRecords(CompanyRecordStore store, RecordRepository records, AccountRepository accounts,
                   @Value("${example.tickets.source:}") String ticketSource) {
        this.store = store;
        this.records = records;
        this.accounts = accounts;
        this.ticketsConnected = !ticketSource.isBlank();
    }

    /** Puts every record; a record put again replaces the one with its key, and one no longer held here is removed. */
    @EventListener(ApplicationReadyEvent.class)
    public void publish() {
        List<CompanyRecordSet.Person> people = accounts.all().stream()
                .map(account -> new CompanyRecordSet.Person(account.id(), account.id(), account.displayName())).toList();
        List<CompanyRecordSet.Assignment> assignments = records.assignments().stream()
                .map(assignment -> new CompanyRecordSet.Assignment(assignment.accountId(), assignment.projectKey(),
                        assignment.responsibility(), assignment.assignedFrom(), assignment.assignedUntil())).toList();
        List<CompanyRecordSet.Approval> approvals = records.approvals().stream()
                .filter(approval -> !ApprovalRequest.PENDING.equals(approval.status()))
                .map(approval -> new CompanyRecordSet.Approval(approval.id(), approval.requester(), approval.approver(),
                        approval.target(), purpose(approval), List.of("READ", "EXPORT"), approval.maxItems(), approval.status(),
                        ApprovalRequest.APPROVED.equals(approval.status()) ? approval.decidedAt() : null,
                        approval.validUntil(), approval.decidedAt(), ApprovalRequest.APPROVED.equals(approval.status()),
                        SOURCE, approval.decidedAt())).toList();
        removeOthers(approvals);
        store.put(null, new CompanyRecordSet(people, List.of("ASSIGNMENT", "APPROVAL"), assignments, approvals, null,
                null, null, null, null, CompanyRule.ALL.stream().map(rule -> rule.toPolicy(ticketsConnected)).toList(),
                officeNetworks()), SOURCE, Instant.now());
    }

    /** The database of this example starts again with the application, while Contexa keeps the records it was given. */
    private void removeOthers(List<CompanyRecordSet.Approval> held) {
        Set<String> ids = held.stream().map(CompanyRecordSet.Approval::id).collect(Collectors.toSet());
        List<String> gone = store.list(null, CompanyRecordKind.APPROVAL, null, null, 1000).stream()
                .filter(stored -> SOURCE.equals(stored.ingestedBy()) && !ids.contains(stored.key()))
                .map(CompanyRecordStore.StoredCompanyRecord::key).toList();
        if (!gone.isEmpty()) {
            store.delete(null, CompanyRecordKind.APPROVAL, gone);
        }
    }

    /** Reports a delivered document, which Contexa counts against the item limit of an approval for its target. */
    @EventListener
    void delivered(DocumentDelivered delivery) {
        CompanyRecordSet.Usage usage = new CompanyRecordSet.Usage(UUID.randomUUID().toString(), delivery.accountId(),
                delivery.document().owner(), 1, Instant.now());
        store.put(null, new CompanyRecordSet(null, null, null, null, null, null, null, null, List.of(usage), null, null),
                SOURCE, usage.at());
    }

    private static String purpose(ApprovalRequest approval) {
        return ApprovalRequest.REJECTED.equals(approval.status())
                ? "REJECTED request: " + approval.purposeEn() : approval.purposeEn();
    }

    void remove(ApprovalRequest approval) {
        store.delete(null, CompanyRecordKind.APPROVAL, List.of(approval.id()));
    }

    /** What Contexa holds of an account now, records other integrations put included. */
    public CompanyRecordSet of(String accountId) {
        return store.ofSubject(null, accountId);
    }

    public List<CompanyRule> rules() {
        return CompanyRule.ALL;
    }

    public CompanyRecordSet company() {
        return store.company(null);
    }

    /** This example runs on one computer, so its loopback address is the office network. */
    private static List<CompanyRecordSet.NetworkZone> officeNetworks() {
        return List.of(new CompanyRecordSet.NetworkZone("127.0.0.0/8", "CORPORATE"),
                new CompanyRecordSet.NetworkZone("::1/128", "CORPORATE"));
    }
}
