package io.contexa.example.connector.github;

import io.contexa.contexacore.autonomous.company.CompanyRecordKind;
import io.contexa.contexacore.autonomous.company.CompanyRecordSet.Ticket;
import io.contexa.contexacore.autonomous.company.CompanyRecordStore;
import io.contexa.contexacore.autonomous.company.InMemoryCompanyRecordStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TicketSyncTest {

    private static final GitHubConnectorProperties PROPERTIES = new GitHubConnectorProperties("acme/tickets", "token",
            "https://api.github.com", "contexa-ticket", "approved", "CHANGE",
            Map.of("Kim-Design", "engineer", "lee-lead", "lead"), Duration.ofSeconds(30), 9, List.of("CHALLENGE", "BLOCK"));

    private final CompanyRecordStore store = new InMemoryCompanyRecordStore();
    private MockRestServiceServer github;
    private GitHubIssues issues;
    private TicketSync sync;

    @BeforeEach
    void connect() {
        RestClient.Builder http = RestClient.builder();
        github = MockRestServiceServer.bindTo(http).ignoreExpectOrder(true).build();
        issues = new GitHubIssues(http, PROPERTIES);
        sync = new TicketSync(issues, new TicketMapper(PROPERTIES), store, PROPERTIES);
    }

    @Test
    void approvedIssueBecomesATicketOfItsAssigneeApprovedByWhoAddedTheLabel() {
        answerIssues(issue(12, "open", "contexa-ticket\"},{\"name\":\"approved", "### Target\\n\\nHX-200\\n\\n### Last day\\n\\n2027-01-31"));
        answerApproval(12);
        sync.sync();

        Ticket ticket = store.ofSubject(null, "engineer").tickets().getFirst();
        assertThat(ticket.id()).isEqualTo("GH-12");
        assertThat(ticket.target()).isEqualTo("HX-200");
        assertThat(ticket.approver()).isEqualTo("lead");
        assertThat(ticket.status()).isEqualTo("APPROVED");
        assertThat(ticket.validFrom()).isEqualTo(Instant.parse("2026-12-20T01:00:00Z"));
        assertThat(ticket.validUntil()).isEqualTo(Instant.parse("2027-02-01T00:00:00Z"));
    }

    @Test
    void issueNobodyApprovedIsNoTicketAndAnApprovedOneEndsWhenItIsClosed() {
        answerIssues(issue(12, "open", "contexa-ticket", "### Target\\n\\nHX-200\\n\\n### Last day\\n\\n2027-01-31")
                + "," + issue(13, "closed", "contexa-ticket\"},{\"name\":\"approved", "### Target\\r\\n\\r\\nHX-200\\r\\n\\r\\n### Last day\\r\\n\\r\\n2027-01-31"));
        answerApproval(13);
        sync.sync();
        assertThat(store.ofSubject(null, "engineer").tickets()).singleElement().satisfies(ticket -> {
            assertThat(ticket.id()).isEqualTo("GH-13");
            assertThat(ticket.status()).isEqualTo("CLOSED");
        });
    }

    @Test
    void issueWithoutBothAnswersAndPullRequestsAreNoTickets() {
        answerIssues(issue(12, "open", "contexa-ticket", "### Target\\n\\n_No response_\\n\\n### Last day\\n\\n2027-01-31")
                + "," + issue(13, "open", "contexa-ticket", "### Target\\n\\nHX-200\\n\\n### Last day\\n\\nsoon")
                + "," + issue(14, "open", "contexa-ticket", "### Target\\n\\nHX-200\\n\\n### Last day\\n\\n2027-01-31")
                .replace("\"title\"", "\"pull_request\":{},\"title\""));
        sync.sync();
        assertThat(store.ofSubject(null, "engineer").tickets()).isEmpty();
    }

    @Test
    void ticketOfAnIssueThatIsGoneIsRemoved() {
        answerIssues(issue(12, "open", "contexa-ticket\"},{\"name\":\"approved", "### Target\\n\\nHX-200\\n\\n### Last day\\n\\n2027-01-31"));
        answerApproval(12);
        sync.sync();
        assertThat(store.list(null, CompanyRecordKind.TICKET, null, null, 10)).hasSize(1);
        github.reset();
        answerIssues("");
        sync.sync();
        assertThat(store.list(null, CompanyRecordKind.TICKET, null, null, 10)).isEmpty();
    }

    @Test
    void decisionThatStopsSomeoneIsCommentedAsPlainText() {
        github.expect(ExpectedCount.once(), requestTo("https://api.github.com/repos/acme/tickets/issues/9/comments"))
                .andExpect(content().string(containsString("Decision: BLOCK"))).andRespond(withSuccess());
        DecisionNotice notice = new DecisionNotice(issues, PROPERTIES);
        Map<String, Object> request = Map.of("requestId", "r1");
        notice.onLayer1Complete("engineer", "BLOCK", null, null, "No approval", null, 10L, request);
        notice.onDecisionApplied("engineer", "BLOCK", "LAYER1", "/documents/57/file", request);
        notice.onDecisionApplied("engineer", "ALLOW", "LAYER1", "/documents/31/file", Map.of("requestId", "r2"));
        github.verify(Duration.ofSeconds(5));
        notice.close();
        assertThat(DecisionNotice.text("engineer", "BLOCK", "/x", "```@someone")).doesNotContain("```@").startsWith("```text\n");
    }

    private void answerIssues(String json) {
        github.expect(ExpectedCount.once(), requestTo(containsString("/repos/acme/tickets/issues?state=all&labels=contexa-ticket")))
                .andRespond(withSuccess("[" + json + "]", MediaType.APPLICATION_JSON));
    }

    private void answerApproval(int number) {
        github.expect(ExpectedCount.once(), requestTo(containsString("/repos/acme/tickets/issues/" + number + "/events")))
                .andRespond(withSuccess("""
                        [{"event":"labeled","actor":{"login":"kim-design"},"label":{"name":"contexa-ticket"},"created_at":"2026-12-19T01:00:00Z"},
                         {"event":"labeled","actor":{"login":"lee-lead"},"label":{"name":"approved"},"created_at":"2026-12-20T01:00:00Z"}]""",
                        MediaType.APPLICATION_JSON));
    }

    private static String issue(int number, String state, String labels, String body) {
        return """
                {"number":%d,"state":"%s","title":"Reuse the HX-200 drawings","body":"%s","assignees":[{"login":"kim-design"}],
                 "labels":[{"name":"%s"}]}""".formatted(number, state, body, labels);
    }
}
