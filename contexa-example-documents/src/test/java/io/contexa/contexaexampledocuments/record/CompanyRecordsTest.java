package io.contexa.contexaexampledocuments.record;

import io.contexa.contexacore.autonomous.company.CompanyRecordSet;
import io.contexa.contexacore.autonomous.company.InMemoryCompanyRecordStore;
import io.contexa.contexaexampledocuments.document.Document;
import io.contexa.contexaexampledocuments.document.DocumentDelivered;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class CompanyRecordsTest {

    private static final Document DESIGN = new Document(21, "HX-200", "DESIGN", "HX-200 관판 도면",
            "HX-200 tube sheet drawing", "design drawing", "Thermal Design Team", "INTERNAL");
    private static final Document HR = new Document(57, "HX-310", "HR", "HX-310 팀원 인사 평가 결과 (인사팀 한정)",
            "HX-310 team performance review results (HR only)", "HR document", "HR Division", "CONFIDENTIAL");

    @Test
    void aChangeTicketStandsForTheApprovalOfProjectDocumentsOnceTicketsAreConnected() {
        for (CompanyRule rule : CompanyRule.ALL) {
            for (boolean connected : new boolean[] {true, false}) {
                CompanyRecordSet.Policy policy = rule.toPolicy(connected);
                boolean takesTicket = connected && Document.PROJECT_DOCUMENTS.equals(rule.category());
                assertThat(policy.requirement()).isEqualTo("APPROVAL");
                assertThat(policy.requiredTicketKind()).isEqualTo(takesTicket ? "CHANGE" : null);
                assertThat(policy.exceptions()).extracting(CompanyRecordSet.Policy.Rule::kind)
                        .isEqualTo(takesTicket ? List.of("ASSIGNED", "TICKET") : List.of("ASSIGNED"));
            }
        }
    }

    @Test
    void eachDeliveredDocumentIsReportedForTheTargetAnApprovalNames() {
        InMemoryCompanyRecordStore store = new InMemoryCompanyRecordStore();
        CompanyRecords records = new CompanyRecords(store, null, null, "");

        Stream.of(DESIGN, DESIGN, HR).map(document -> new DocumentDelivered("engineer", document))
                .forEach(records::delivered);

        List<CompanyRecordSet.Usage> usage = store.ofSubject(null, "engineer").usage();
        assertThat(usage).extracting(CompanyRecordSet.Usage::target).containsExactlyInAnyOrder("HX-200", "HX-200",
                "HR-DIVISION");
        assertThat(usage).allMatch(used -> used.items() == 1 && used.at() != null);
    }
}
