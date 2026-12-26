package io.contexa.contexaexampledocuments.document;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Writes a document as a one-page PDF that any viewer opens. */
final class PdfFile {

    private PdfFile() {
    }

    static byte[] of(Document document) {
        String page = text(28, 72, 760, document.titleEn())
                + text(13, 72, 720, "Document " + document.no() + "  |  " + document.documentType())
                + text(13, 72, 700, "Project " + document.projectKey() + "  |  " + document.department())
                + text(11, 72, 660, "Sample data of the CONTEXA document example. No real person or company is described.");
        List<String> objects = List.of(
                "<</Type/Catalog/Pages 2 0 R>>",
                "<</Type/Pages/Kids[3 0 R]/Count 1>>",
                "<</Type/Page/Parent 2 0 R/MediaBox[0 0 842 842]/Contents 4 0 R/Resources<</Font<</F1 5 0 R>>>>>>",
                "<</Length " + page.length() + ">>\nstream\n" + page + "\nendstream",
                "<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>");
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        write(file, "%PDF-1.4\n");
        for (int index = 0; index < objects.size(); index++) {
            offsets.add(file.size());
            write(file, (index + 1) + " 0 obj\n" + objects.get(index) + "\nendobj\n");
        }
        int table = file.size();
        write(file, "xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n");
        offsets.forEach(offset -> write(file, "%010d 00000 n \n".formatted(offset)));
        write(file, "trailer\n<</Size " + (objects.size() + 1) + "/Root 1 0 R>>\nstartxref\n" + table + "\n%%EOF\n");
        return file.toByteArray();
    }

    private static String text(int size, int x, int y, String value) {
        String escaped = value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
        return "BT /F1 " + size + " Tf " + x + " " + y + " Td (" + escaped + ") Tj ET\n";
    }

    private static void write(ByteArrayOutputStream file, String text) {
        file.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}
