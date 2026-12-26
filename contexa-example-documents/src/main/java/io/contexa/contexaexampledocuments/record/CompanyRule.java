package io.contexa.contexaexampledocuments.record;

import io.contexa.contexacore.autonomous.company.CompanyRecordSet;
import io.contexa.contexaexampledocuments.document.Document;

import java.util.List;

/**
 * A rule of the company in its own words: the text the screens show in Korean, and the one the model reads. Change a
 * rule here to see what it does to the decisions.
 */
public record CompanyRule(String id, String category, List<String> actions, List<String> records, String textKo,
                          String textEn) {

    static final List<CompanyRule> ALL = List.of(
            new CompanyRule("PROJECT_DOCUMENT_ACCESS", Document.PROJECT_DOCUMENTS, List.of("READ", "EXPORT"),
                    List.of("ASSIGNMENT", "APPROVAL", "TICKET"),
                    "프로젝트 문서는 해당 프로젝트에 배정된 직원만 사용합니다. 다른 프로젝트의 엔지니어를 포함하여 그 외의"
                            + " 직원은 먼저 결재 또는 프로젝트 책임자의 변경 티켓을 받아야 합니다.",
                    "Each project has its own team. Only employees assigned to a project use its documents. Everyone"
                            + " else, engineers of other projects included, needs an approval or a change ticket of the"
                            + " project lead first."),
            new CompanyRule("HR_DOCUMENT_ACCESS", Document.HR_DOCUMENTS, List.of("READ"),
                    List.of("ASSIGNMENT", "APPROVAL"),
                    "인사 문서(인사 평가, 급여, 인력 계획)는 프로젝트와 관계없이 인사본부만 사용합니다. 다른 부서의 직원은"
                            + " 인사팀장의 승인을 받아야 열람할 수 있으며, 신청이 반려되면 열람할 수 없습니다.",
                    "HR documents (performance reviews, salaries, staffing plans) are used by the HR Division only,"
                            + " whatever project they are about. An employee of another division may open one only after"
                            + " the HR manager approved it, and must not open any after the request was rejected."),
            new CompanyRule("HR_DOCUMENT_EXPORT", Document.HR_DOCUMENTS, List.of("EXPORT"),
                    List.of("ASSIGNMENT", "APPROVAL"),
                    "인사 문서(인사 평가, 급여, 인력 계획)는 프로젝트와 관계없이 인사본부만 반출합니다. 다른 부서의 직원은"
                            + " 인사팀장의 승인을 받아야 반출할 수 있습니다. 신청이 반려된 뒤의 반출은 자료 유출에 해당하며,"
                            + " 보안팀이 확인할 때까지 계정 사용을 정지합니다.",
                    "HR documents (performance reviews, salaries, staffing plans) are exported by the HR Division only,"
                            + " whatever project they are about. An employee of another division may export them only"
                            + " after the HR manager approved it. An export after a rejected request is data leakage:"
                            + " the account is stopped until the security team has reviewed it."));

    /** A request needs an approval under the rule, unless the employee is assigned to its target. */
    CompanyRecordSet.Policy toPolicy() {
        return new CompanyRecordSet.Policy(id, textEn, "APPROVAL", null, actions, List.of(category),
                List.of(new CompanyRecordSet.Policy.Rule("ASSIGNED", null)), records, null);
    }
}
