package io.contexa.contexaexampledocuments.document;

import io.contexa.contexacommon.annotation.Protectable;
import org.springframework.stereotype.Service;

/**
 * The same files, decided by Contexa.
 * <p>
 * Without {@code sync} the method answers at once and the model decides beside it: a decision that blocks cuts a
 * response that is still being sent and stops the next requests. With {@code sync = true} the method runs only after
 * the decision allows it.
 */
@Service
public class ProtectedDocuments {

    private final DocumentFiles files;

    ProtectedDocuments(DocumentFiles files) {
        this.files = files;
    }

    @Protectable(actions = "READ")
    public byte[] read(Document document) {
        return files.read(document);
    }

    /**
     * A confidential file. An ALLOW answers the reads of the same session for 15 minutes; an export-sensitive method is
     * decided each time, so what an account may do with its work documents says nothing about these.
     */
    @Protectable(actions = "READ", exportSensitive = true)
    public byte[] readConfidential(Document document) {
        return files.read(document);
    }

    @Protectable(sync = true, actions = "READ")
    public byte[] readAfterDecision(Document document) {
        return files.read(document);
    }

    /** An EXPORT is decided each time, also while an earlier decision still allows the account to read. */
    @Protectable(actions = "EXPORT")
    public DocumentArchive archive(String projectKey, String groupKey) {
        return files.archive(projectKey, groupKey);
    }

    @Protectable(sync = true, actions = "EXPORT")
    public DocumentArchive archiveAfterDecision(String projectKey, String groupKey) {
        return files.archive(projectKey, groupKey);
    }
}
