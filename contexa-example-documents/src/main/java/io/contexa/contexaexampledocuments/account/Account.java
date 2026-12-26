package io.contexa.contexaexampledocuments.account;

/** A user of this application, as its own account table holds the user. */
public record Account(String id, String displayName, String email, String password, String role) {

    public static final String ENGINEER = "ENGINEER";
    public static final String LEAD = "LEAD";
    public static final String ADMIN = "ADMIN";
}
