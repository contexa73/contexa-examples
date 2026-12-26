package io.contexa.contexaexampledocuments.document;

import org.springframework.stereotype.Service;

/** Hands the files over without any decision: what the application did before Contexa was added. */
@Service
public class DocumentFiles {

    private final DocumentRepository documents;
    private final ArchiveProperties archive;

    DocumentFiles(DocumentRepository documents, ArchiveProperties archive) {
        this.documents = documents;
        this.archive = archive;
    }

    public byte[] read(Document document) {
        return PdfFile.of(document);
    }

    public DocumentArchive archive(String projectKey, String groupKey) {
        return new DocumentArchive(documents.of(projectKey, groupKey), archive);
    }
}
