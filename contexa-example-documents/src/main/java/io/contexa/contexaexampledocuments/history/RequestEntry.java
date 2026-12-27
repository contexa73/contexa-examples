package io.contexa.contexaexampledocuments.history;

import io.contexa.contexaexampledocuments.control.ControlMode;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.time.Instant;

/** One download request and what became of it, as this application measured it. */
public final class RequestEntry {

    /** A body written to the client while the request runs. */
    @FunctionalInterface
    public interface Transfer {
        void run() throws IOException;
    }

    private static final String ATTRIBUTE = RequestEntry.class.getName();

    private final long id;
    private final Integer documentNo;
    private final String projectKey;
    private final String groupKey;
    private final ControlMode control;
    private final Instant startedAt = Instant.now();
    private volatile String requestId;
    private volatile Integer status;
    private volatile Instant endedAt;
    private volatile long sentBytes;
    private volatile long expectedBytes;
    private volatile boolean interrupted;

    RequestEntry(long id, Integer documentNo, String projectKey, String groupKey, ControlMode control) {
        this.id = id;
        this.documentNo = documentNo;
        this.projectKey = projectKey;
        this.groupKey = groupKey;
        this.control = control;
    }

    /** The entry of the request, which {@code RequestHistoryFilter} opened. */
    public static RequestEntry of(HttpServletRequest request) {
        return (RequestEntry) request.getAttribute(ATTRIBUTE);
    }

    void attach(HttpServletRequest request) {
        request.setAttribute(ATTRIBUTE, this);
    }

    public void expects(long bytes) {
        expectedBytes = bytes;
    }

    public void sent(long bytes) {
        sentBytes = bytes;
    }

    /** Runs the transfer and notes when it ended and whether it was cut before its end. */
    public void stream(Transfer transfer) throws IOException {
        try {
            transfer.run();
        } catch (IOException | RuntimeException e) {
            interrupted = true;
            throw e;
        } finally {
            endedAt = Instant.now();
        }
    }

    void answered(int status, String requestId, boolean streaming) {
        this.status = status;
        this.requestId = requestId;
        if (!streaming && endedAt == null) {
            endedAt = Instant.now();
        }
    }

    public long id() {
        return id;
    }

    /** The document, or null for a ZIP of a group. */
    public Integer documentNo() {
        return documentNo;
    }

    public String projectKey() {
        return projectKey;
    }

    public String groupKey() {
        return groupKey;
    }

    public ControlMode control() {
        return control;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Instant endedAt() {
        return endedAt;
    }

    public Integer status() {
        return status;
    }

    public String requestId() {
        return requestId;
    }

    public long sentBytes() {
        return sentBytes;
    }

    public long expectedBytes() {
        return expectedBytes;
    }

    /** Whether the transfer was cut before its last byte. */
    public boolean interrupted() {
        return interrupted;
    }

    public boolean delivered() {
        return status != null && status == 200 && !interrupted;
    }
}
