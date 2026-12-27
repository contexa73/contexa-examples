package io.contexa.contexaexampledocuments.document;

/** A document this application handed over to an employee, alone or in a ZIP. */
public record DocumentDelivered(String accountId, Document document) {
}
