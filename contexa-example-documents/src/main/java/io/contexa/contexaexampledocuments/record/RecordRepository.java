package io.contexa.contexaexampledocuments.record;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/** The assignments and approvals this application keeps for its own work. */
@Repository
public class RecordRepository {

    private static final String APPROVALS = """
            select no, requester, target, purpose_ko, purpose_en, max_items, status, approver, requested_at,
                   decided_at, valid_until
              from approval""";

    private final JdbcClient jdbc;

    RecordRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ProjectAssignment> assignments() {
        return jdbc.sql("""
                        select account_id, project_key, responsibility, assigned_from, assigned_until
                          from assignment order by account_id, project_key""")
                .query(ProjectAssignment.class).list();
    }

    public List<ApprovalRequest> approvals() {
        return jdbc.sql(APPROVALS + " order by no").query((row, index) -> new ApprovalRequest(
                row.getLong("no"), row.getString("requester"), row.getString("target"), row.getString("purpose_ko"),
                row.getString("purpose_en"), row.getInt("max_items"), row.getString("status"), row.getString("approver"),
                instant(row.getTimestamp("requested_at")), instant(row.getTimestamp("decided_at")),
                instant(row.getTimestamp("valid_until")))).list();
    }

    void request(String requester, String target, String purposeKo, String purposeEn, int maxItems) {
        jdbc.sql("""
                        insert into approval (requester, target, purpose_ko, purpose_en, max_items, status, requested_at)
                        values (?, ?, ?, ?, ?, ?, ?)""")
                .params(requester, target, purposeKo, purposeEn, maxItems, ApprovalRequest.PENDING,
                        Timestamp.from(Instant.now())).update();
    }

    boolean approve(long no, String approver, Instant validUntil) {
        return jdbc.sql("""
                        update approval set status = ?, approver = ?, decided_at = ?, valid_until = ?
                         where no = ? and status = ?""")
                .params(ApprovalRequest.APPROVED, approver, Timestamp.from(Instant.now()), Timestamp.from(validUntil), no,
                        ApprovalRequest.PENDING).update() == 1;
    }

    boolean withdraw(long no, String requester) {
        return jdbc.sql("delete from approval where no = ? and requester = ?").params(no, requester).update() == 1;
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }
}
