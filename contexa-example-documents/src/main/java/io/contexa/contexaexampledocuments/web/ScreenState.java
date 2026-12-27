package io.contexa.contexaexampledocuments.web;

import io.contexa.contexacore.autonomous.company.CompanyRecordSet;
import io.contexa.contexaexampledocuments.agent.ExampleAgent;
import io.contexa.contexaexampledocuments.document.Document;
import io.contexa.contexaexampledocuments.history.DecisionLog;
import io.contexa.contexaexampledocuments.history.DecisionStates;
import io.contexa.contexaexampledocuments.history.RequestEntry;
import io.contexa.contexaexampledocuments.record.ApprovalRequest;
import io.contexa.contexaexampledocuments.record.CompanyRule;
import io.contexa.contexaexampledocuments.record.ProjectAssignment;

import java.time.Instant;
import java.util.List;

/** Everything the screens show, read from the tables, from the request history and from Contexa at the time of asking. */
record ScreenState(Instant now, User user, String control, int thresholdPerHour, String model, boolean observing,
                   String action, Running running, Instant resetAt, List<Document> documents, List<Request> requests,
                   List<DecisionStates.ChangeMark> changes, Records records, Agent agent) {

    record User(String id, String role) {
    }

    /** The analysis that runs now; the second layer means the first one was not sure. */
    record Running(Instant startedAt, boolean secondLayer) {
    }

    record Request(long id, Integer no, String project, String group, String control, Integer status, Instant startedAt,
                   Instant endedAt, long sentBytes, long expectedBytes, boolean interrupted, Decision decision) {

        static Request of(RequestEntry entry, DecisionLog.Decision decision) {
            return new Request(entry.id(), entry.documentNo(), entry.projectKey(), entry.groupKey(),
                    entry.control().name(), entry.status(), entry.startedAt(), entry.endedAt(), entry.sentBytes(),
                    entry.expectedBytes(), entry.interrupted(), Decision.of(decision));
        }
    }

    record Decision(String action, Instant startedAt, Instant decidedAt, boolean secondLayer, String reason,
                    String error) {

        static Decision of(DecisionLog.Decision decision) {
            return decision == null ? null : new Decision(decision.action(), decision.startedAt(), decision.decidedAt(),
                    decision.secondLayer(), decision.reason(), decision.error());
        }
    }

    record Records(List<ProjectAssignment> assignments, List<ApprovalRequest> approvals,
                   List<CompanyRecordSet.Ticket> tickets, boolean ticketsConnected, List<CompanyRule> rules) {
    }

    /** @param confirmation where the confirmation that the last run asked for stands, or null */
    record Agent(String id, String action, String confirmation, List<ExampleAgent.Run> runs) {
    }
}
