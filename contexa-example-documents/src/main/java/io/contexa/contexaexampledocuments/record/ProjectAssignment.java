package io.contexa.contexaexampledocuments.record;

import java.time.LocalDate;

/** An employee's assignment to a project, as this application's assignment table holds it. */
public record ProjectAssignment(String accountId, String projectKey, String responsibility, LocalDate assignedFrom,
                                LocalDate assignedUntil) {
}
