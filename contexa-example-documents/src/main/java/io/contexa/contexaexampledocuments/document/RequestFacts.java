package io.contexa.contexaexampledocuments.document;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * States what a request asks for, from the document table, as the request attributes Contexa reads. The model then
 * sees the document and not only a URL with a number in it. Only stored facts are written, never an opinion about
 * the request.
 */
public final class RequestFacts {

    private static final String LABEL = "ctxa.context.resourceBusinessLabel";
    private static final String CATEGORY = "ctxa.context.resourceCategory";
    private static final String SENSITIVITY = "ctxa.context.resourceSensitivity";
    private static final String SENSITIVE = "ctxa.context.isSensitiveResource";
    private static final String SCOPE = "ctxa.context.resourceScope";
    private static final String ITEMS = "ctxa.context.requestItems";
    private static final String SOURCE = " (source: document table)";

    private RequestFacts() {
    }

    public static void document(HttpServletRequest request, Document document) {
        write(request, document, "Document " + document.no() + " '" + document.titleEn() + "' ("
                + document.documentType() + ") of project " + document.projectKey() + ", written by "
                + document.department() + SOURCE);
        request.setAttribute(ITEMS, 1);
    }

    static void archive(HttpServletRequest request, List<Document> documents) {
        Document first = documents.getFirst();
        write(request, first, "ZIP of " + documents.size() + " documents of project " + first.projectKey() + ": "
                + String.join("; ", documents.stream().map(Document::titleEn).toList()) + ", written by "
                + first.department() + SOURCE);
        request.setAttribute(ITEMS, documents.size());
    }

    public static void drawingHistory(HttpServletRequest request, String projectKey, int items, int stored) {
        request.setAttribute(LABEL, "Export of " + items + " drawing revisions from project " + projectKey
                + ", which holds " + stored + SOURCE);
        request.setAttribute(SENSITIVITY, "INTERNAL");
        request.setAttribute(SENSITIVE, false);
        request.setAttribute(SCOPE, "projectKey=" + projectKey);
        request.setAttribute(ITEMS, items);
    }

    private static void write(HttpServletRequest request, Document document, String label) {
        request.setAttribute(LABEL, label);
        request.setAttribute(CATEGORY, document.category());
        request.setAttribute(SENSITIVITY, document.sensitivity());
        request.setAttribute(SENSITIVE, document.confidential());
        request.setAttribute(SCOPE, document.scope());
    }
}
