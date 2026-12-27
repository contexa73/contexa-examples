package io.contexa.contexaexampledocuments.document;

import io.contexa.contexaexampledocuments.control.ControlMode;
import io.contexa.contexaexampledocuments.control.ControlSelection;
import io.contexa.contexaexampledocuments.history.RequestEntry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** Downloads one document or a group of them, under the control the account chose. */
@RestController
class DocumentController {

    static final String ARCHIVE_BYTES = "X-Archive-Bytes";

    private final DocumentRepository documents;
    private final DocumentFiles files;
    private final ProtectedDocuments protectedDocuments;
    private final ControlSelection controls;
    private final ApplicationEventPublisher events;

    DocumentController(DocumentRepository documents, DocumentFiles files, ProtectedDocuments protectedDocuments,
                       ControlSelection controls, ApplicationEventPublisher events) {
        this.documents = documents;
        this.files = files;
        this.protectedDocuments = protectedDocuments;
        this.controls = controls;
        this.events = events;
    }

    @GetMapping("/documents/{no}/file")
    ResponseEntity<byte[]> file(@PathVariable int no, HttpServletRequest request, Authentication account) {
        Document document = documents.get(no);
        RequestFacts.document(request, document);
        byte[] file = switch (controls.of(account.getName())) {
            case NONE, THRESHOLD -> files.read(document);
            case CONTEXA_ASYNC -> document.confidential() ? protectedDocuments.readConfidential(document)
                    : protectedDocuments.read(document);
            case CONTEXA_SYNC -> protectedDocuments.readAfterDecision(document);
        };
        RequestEntry.of(request).sent(file.length);
        events.publishEvent(new DocumentDelivered(account.getName(), document));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment("document-" + no + ".pdf")).body(file);
    }

    @GetMapping("/documents/archive")
    ResponseEntity<StreamingResponseBody> archive(@RequestParam String project, @RequestParam String group,
                                                  HttpServletRequest request, HttpServletResponse response,
                                                  Authentication account) {
        RequestFacts.archive(request, documents.of(project, group));
        ControlMode control = controls.of(account.getName());
        DocumentArchive archive = switch (control) {
            case NONE, THRESHOLD -> files.archive(project, group);
            case CONTEXA_ASYNC -> protectedDocuments.archive(project, group);
            case CONTEXA_SYNC -> protectedDocuments.archiveAfterDecision(project, group);
        };
        RequestEntry entry = RequestEntry.of(request);
        entry.expects(archive.expectedBytes());
        String accountId = account.getName();
        StreamingResponseBody body = out ->
                entry.stream(() -> archive.writeTo(new ResponseFlushingStream(out, response), entry::sent,
                        document -> events.publishEvent(new DocumentDelivered(accountId, document))));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment(project + "-" + group + ".zip"))
                .header(ARCHIVE_BYTES, Long.toString(archive.expectedBytes())).body(body);
    }

    private static String attachment(String name) {
        return ContentDisposition.attachment().filename(name).build().toString();
    }
}
