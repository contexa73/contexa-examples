package io.contexa.contexaexampledocuments.control;

/** The control an account's document requests go through, so that the same requests can be compared. */
public enum ControlMode {

    /** The permission check alone. */
    NONE,

    /** A rule on the number of downloads an hour. */
    THRESHOLD,

    /** {@code @Protectable}: the model decides beside the request. */
    CONTEXA_ASYNC,

    /** {@code @Protectable(sync = true)}: the model decides before the request runs. */
    CONTEXA_SYNC;

    /** The control an agent of the account goes through: the threshold rule counts downloads of the employee only. */
    public ControlMode forAgent() {
        return this == THRESHOLD ? NONE : this;
    }
}
