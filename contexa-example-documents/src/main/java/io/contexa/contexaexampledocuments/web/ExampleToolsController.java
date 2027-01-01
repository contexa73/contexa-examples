package io.contexa.contexaexampledocuments.web;

import io.contexa.contexacommon.enums.ZeroTrustAction;
import io.contexa.contexacommon.security.subject.SubjectKind;
import io.contexa.contexacore.autonomous.agent.AgentConfirmationService;
import io.contexa.contexacore.autonomous.company.CompanyRecordKind;
import io.contexa.contexacore.autonomous.company.CompanyRecordSet;
import io.contexa.contexacore.autonomous.repository.ZeroTrustActionRepository;
import io.contexa.contexacore.autonomous.repository.ZeroTrustSubject;
import io.contexa.contexacore.properties.SecurityZeroTrustProperties;
import io.contexa.contexaexampledocuments.account.Account;
import io.contexa.contexaexampledocuments.account.SignedInAccount;
import io.contexa.contexaexampledocuments.agent.ExampleAgent;
import io.contexa.contexaexampledocuments.control.ControlMode;
import io.contexa.contexaexampledocuments.control.ControlSelection;
import io.contexa.contexaexampledocuments.control.ThresholdRule;
import io.contexa.contexaexampledocuments.document.DocumentRepository;
import io.contexa.contexaexampledocuments.history.DecisionLog;
import io.contexa.contexaexampledocuments.history.DecisionStates;
import io.contexa.contexaexampledocuments.history.RequestHistory;
import io.contexa.contexaexampledocuments.record.CompanyRecords;
import io.contexa.contexaexampledocuments.record.RecordRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/**
 * The controls of the demonstration. They answer while Contexa blocks the account, which is why they stand outside its
 * enforcement ({@code SecurityConfig}); they hand out no document. A real application has none of this.
 */
@RestController
@RequestMapping("/example-tools")
class ExampleToolsController {

    private final SignedInAccount accounts;
    private final ControlSelection controls;
    private final ThresholdRule threshold;
    private final DocumentRepository documents;
    private final RequestHistory history;
    private final DecisionLog decisions;
    private final DecisionStates states;
    private final CompanyRecords companyRecords;
    private final RecordRepository records;
    private final ExampleAgent agent;
    private final AgentConfirmationService confirmations;
    private final ZeroTrustActionRepository actions;
    private final DecisionReset decisionReset;
    private final SecurityZeroTrustProperties zeroTrust;
    private final String model;

    ExampleToolsController(SignedInAccount accounts, ControlSelection controls, ThresholdRule threshold,
                           DocumentRepository documents, RequestHistory history, DecisionLog decisions,
                           DecisionStates states, CompanyRecords companyRecords, RecordRepository records,
                           ExampleAgent agent, AgentConfirmationService confirmations,
                           ZeroTrustActionRepository actions, DecisionReset decisionReset,
                           SecurityZeroTrustProperties zeroTrust,
                           @Value("${contexa.security.tiered.llm.layer1.model:}") String model) {
        this.accounts = accounts;
        this.controls = controls;
        this.threshold = threshold;
        this.documents = documents;
        this.history = history;
        this.decisions = decisions;
        this.states = states;
        this.companyRecords = companyRecords;
        this.records = records;
        this.agent = agent;
        this.confirmations = confirmations;
        this.actions = actions;
        this.decisionReset = decisionReset;
        this.zeroTrust = zeroTrust;
        this.model = model;
    }

    @GetMapping("/state")
    ScreenState state(HttpServletRequest request) {
        Account account = accounts.of(request);
        String id = account.id();
        DecisionLog.Decision running = decisions.running(id);
        CompanyRecordSet held = companyRecords.of(id);
        boolean lead = Account.LEAD.equals(account.role());
        return new ScreenState(Instant.now(), new ScreenState.User(id, account.role()), controls.of(id).name(),
                threshold.perHour(), model, !zeroTrust.isEnforcementEnabled(), states.of(id, request).name(),
                running == null ? null : new ScreenState.Running(running.startedAt(), running.secondLayer()),
                history.resetAt(id), documents.all(),
                history.of(id).stream()
                        .map(entry -> ScreenState.Request.of(entry, decisions.of(entry.requestId()))).toList(),
                states.changes(id),
                new ScreenState.Records(records.assignments(),
                        records.approvals().stream().filter(row -> lead || row.requester().equals(id)).toList(),
                        held.tickets(), held.integratedKinds().contains(CompanyRecordKind.TICKET)
                                || companyRecords.company().integratedKinds().contains(CompanyRecordKind.TICKET),
                        companyRecords.rules()),
                new ScreenState.Agent(agent.id(), agentAction(id).name(), confirmation(agent.runs(id)), agent.runs(id)));
    }

    /** Chooses the control of the account's next requests. Every control starts from a clean state. */
    @PostMapping("/control")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void control(@RequestParam ControlMode mode, HttpServletRequest request) {
        Account account = accounts.of(request);
        reset(account, request);
        controls.choose(account.id(), mode);
    }

    /** Removes the decisions and what Contexa learned of the account, unless it is blocked. The request history stays. */
    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(HttpServletRequest request) {
        reset(accounts.of(request), request);
    }

    /** Has the example agent ask for drawing revisions on behalf of the signed-in employee. */
    @PostMapping("/agent-run")
    ExampleAgent.Run run(@RequestParam int items, HttpServletRequest request) {
        Account account = accounts.of(request);
        if (items < 1 || items > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return agent.run(account.id(), items, controls.of(account.id()).forAgent().name());
    }

    private void reset(Account account, HttpServletRequest request) {
        if (states.of(account.id(), request) == ZeroTrustAction.BLOCK) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        decisionReset.reset(account.id(), request);
        if (agentAction(account.id()) != ZeroTrustAction.BLOCK) {
            decisionReset.resetAgents(account.id());
        }
        history.reset(account.id());
        states.reset(account.id());
    }

    private String confirmation(List<ExampleAgent.Run> runs) {
        ExampleAgent.Refusal refusal = runs.isEmpty() ? null : runs.getFirst().refusal();
        return refusal == null || refusal.confirmationId() == null ? null
                : confirmations.status(refusal.confirmationId()).map(found -> found.status().name()).orElse(null);
    }

    private ZeroTrustAction agentAction(String accountId) {
        return new ZeroTrustSubject(null, accountId, SubjectKind.DELEGATED_AGENT, agent.id(), null)
                .currentAction(actions);
    }
}
