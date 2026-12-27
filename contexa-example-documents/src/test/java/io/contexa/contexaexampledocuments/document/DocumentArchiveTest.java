package io.contexa.contexaexampledocuments.document;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentArchiveTest {

    private static final List<Document> DOCUMENTS = List.of(
            new Document(31, "HX-310", "DESIGN", "HX-310 관판 도면", "HX-310 tube sheet drawing", "design drawing",
                    "Thermal Design Team", "INTERNAL"),
            new Document(32, "HX-310", "DESIGN", "HX-310 배플 판 도면", "HX-310 baffle plate drawing", "design drawing",
                    "Thermal Design Team", "INTERNAL"));

    @Test
    void archiveHoldsEachDocumentWithItsScanAndReportsWhatWasSent() throws Exception {
        DocumentArchive archive = new DocumentArchive(DOCUMENTS,
                new ArchiveProperties(DataSize.ofMegabytes(1), DataSize.ofGigabytes(1)));
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        AtomicLong sent = new AtomicLong();
        List<Document> delivered = new ArrayList<>();
        archive.writeTo(file, sent::set, delivered::add);

        List<String> names = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file.toByteArray()))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                names.add(entry.getName());
                assertThat(new String(zip.readNBytes(2))).isEqualTo(entry.getName().endsWith(".pdf") ? "%P" : "BM");
            }
        }
        assertThat(names).containsExactly("31.pdf", "31-scan.bmp", "32.pdf", "32-scan.bmp");
        assertThat(sent.get()).isPositive().isLessThanOrEqualTo(archive.expectedBytes());
        assertThat(archive.expectedBytes()).isBetween(1_000_000L, 1_060_000L);
        assertThat(delivered).isEqualTo(DOCUMENTS);
    }

    @Test
    void archiveCutDuringATransferReportsOnlyTheDocumentsHandedOver() {
        DocumentArchive archive = new DocumentArchive(DOCUMENTS,
                new ArchiveProperties(DataSize.ofMegabytes(1), DataSize.ofGigabytes(1)));
        long firstDocument = archive.expectedBytes() / DOCUMENTS.size();
        List<Document> delivered = new ArrayList<>();

        assertThatThrownBy(() -> archive.writeTo(new ByteArrayOutputStream(), sent -> {
            if (sent > firstDocument) {
                throw new IllegalStateException("cut");
            }
        }, delivered::add)).hasMessage("cut");

        assertThat(delivered).containsExactly(DOCUMENTS.getFirst());
    }
}
