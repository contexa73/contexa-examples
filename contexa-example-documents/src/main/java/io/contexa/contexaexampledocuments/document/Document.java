package io.contexa.contexaexampledocuments.document;

/**
 * A document of a project. {@code groupKey} is DESIGN or HR: this application lets the members of a project download
 * both, which is the permission the example starts from.
 */
public record Document(int no, String projectKey, String groupKey, String titleKo, String titleEn, String documentType,
                       String department, String sensitivity) {

    public static final String PROJECT_DOCUMENTS = "PROJECT_DOCUMENTS";
    public static final String HR_DOCUMENTS = "HR_DOCUMENTS";

    private static final String HR = "HR";

    /** Who the document belongs to in this application's records: its project, or the HR Division. */
    public String scope() {
        return (HR.equals(groupKey) ? "department=" : "projectKey=") + owner();
    }

    /** The target that assignments, approvals and tickets name for the document. */
    public String owner() {
        return HR.equals(groupKey) ? "HR-DIVISION" : projectKey;
    }

    /** The kind of document the company's rules are written for. */
    public String category() {
        return HR.equals(groupKey) ? HR_DOCUMENTS : PROJECT_DOCUMENTS;
    }

    public boolean confidential() {
        return "CONFIDENTIAL".equals(sensitivity);
    }
}
