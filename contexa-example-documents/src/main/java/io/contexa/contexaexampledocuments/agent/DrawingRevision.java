package io.contexa.contexaexampledocuments.agent;

import java.time.LocalDate;

/** One revision of a drawing, as the revision table holds it. */
public record DrawingRevision(int no, String projectKey, String drawing, int revision, LocalDate revisedOn,
                              String change) {
}
