package io.contexa.contexaexampledocuments.record;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;

/** The approval work of this application: an engineer asks, the project lead approves. */
@RestController
@RequestMapping("/records/approvals")
class RecordController {

    private static final String PROJECT = "HX-200";
    private static final String PURPOSE_KO = "HX-310 설계에 재사용할 도면 검토";
    private static final String PURPOSE_EN = "Review HX-200 drawings to reuse in the HX-310 design";

    private final RecordRepository records;
    private final CompanyRecords companyRecords;
    private final int maxItems;

    RecordController(RecordRepository records, CompanyRecords companyRecords,
                     @Value("${example.approval.max-items:20}") int maxItems) {
        this.records = records;
        this.companyRecords = companyRecords;
        this.maxItems = maxItems;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void request(Authentication account) {
        records.request(account.getName(), PROJECT, PURPOSE_KO, PURPOSE_EN, maxItems);
    }

    @PostMapping("/{no}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approve(@PathVariable long no, Authentication account) {
        if (!records.approve(no, account.getName(), Instant.now().plus(Duration.ofDays(30)))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        companyRecords.publish();
    }

    @PostMapping("/{no}/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@PathVariable long no, Authentication account) {
        ApprovalRequest approval = records.approvals().stream().filter(row -> row.no() == no).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!records.withdraw(no, account.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        companyRecords.remove(approval);
    }
}
