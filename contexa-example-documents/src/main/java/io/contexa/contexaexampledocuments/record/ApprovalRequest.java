package io.contexa.contexaexampledocuments.record;

import java.time.Instant;

/** An approval an employee asked for, as this application's approval table holds it. */
public record ApprovalRequest(long no, String requester, String target, String purposeKo, String purposeEn,
                              int maxItems, String status, String approver, Instant requestedAt, Instant decidedAt,
                              Instant validUntil) {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    public String id() {
        return "AP-" + no;
    }
}
