package io.contexa.contexaexampledocuments.document;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** The documents of a group as one ZIP: each document and its scanned original, a grayscale bitmap. */
public final class DocumentArchive {

    private static final int CHUNK = 64 * 1024;
    private static final int BITMAP_HEADER = 14 + 40 + 256 * 4;
    private static final int BITMAP_WIDTH = 2048;

    private final List<Document> documents;
    private final int rowsPerScan;
    private final long bytesPerSecond;

    DocumentArchive(List<Document> documents, ArchiveProperties properties) {
        this.documents = documents;
        this.rowsPerScan = (int) (properties.size().toBytes() / documents.size() / BITMAP_WIDTH);
        this.bytesPerSecond = properties.bytesPerSecond().toBytes();
    }

    public List<Document> documents() {
        return documents;
    }

    /** The bytes the scans take, which the screen compares the received bytes with. */
    public long expectedBytes() {
        return (long) documents.size() * (BITMAP_HEADER + (long) rowsPerScan * BITMAP_WIDTH);
    }

    /**
     * Writes the ZIP at the configured speed. Reports the bytes handed over after each part, and each document once it is
     * handed over in full.
     */
    public void writeTo(OutputStream out, LongConsumer sent, Consumer<Document> delivered) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out);
        zip.setLevel(Deflater.NO_COMPRESSION);
        long written = 0;
        long started = System.nanoTime();
        for (Document document : documents) {
            zip.putNextEntry(new ZipEntry(document.no() + ".pdf"));
            zip.write(PdfFile.of(document));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry(document.no() + "-scan.bmp"));
            zip.write(bitmapHeader());
            Random noise = new Random(document.no());
            byte[] chunk = new byte[CHUNK];
            long left = (long) rowsPerScan * BITMAP_WIDTH;
            while (left > 0) {
                noise.nextBytes(chunk);
                int length = (int) Math.min(chunk.length, left);
                zip.write(chunk, 0, length);
                zip.flush();
                left -= length;
                written += length;
                sent.accept(written);
                pause(started, written);
            }
            zip.closeEntry();
            delivered.accept(document);
        }
        zip.finish();
        zip.flush();
    }

    private void pause(long started, long written) throws IOException {
        long due = started + (long) (written * 1e9 / bytesPerSecond);
        long wait = (due - System.nanoTime()) / 1_000_000;
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Transfer interrupted", e);
            }
        }
    }

    private byte[] bitmapHeader() {
        int pixels = rowsPerScan * BITMAP_WIDTH;
        ByteBuffer header = ByteBuffer.allocate(BITMAP_HEADER).order(ByteOrder.LITTLE_ENDIAN);
        header.put((byte) 'B').put((byte) 'M').putInt(BITMAP_HEADER + pixels).putInt(0).putInt(BITMAP_HEADER);
        header.putInt(40).putInt(BITMAP_WIDTH).putInt(rowsPerScan).putShort((short) 1).putShort((short) 8);
        header.putInt(0).putInt(pixels).putInt(2835).putInt(2835).putInt(256).putInt(0);
        for (int gray = 0; gray < 256; gray++) {
            header.put((byte) gray).put((byte) gray).put((byte) gray).put((byte) 0);
        }
        return header.array();
    }
}
