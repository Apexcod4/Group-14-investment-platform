package com.kernel.automation;

/** What happened when a plan's purchase was attempted. */
public enum ExecutionResult {
    SUCCESS,
    INSUFFICIENT_FUNDS,
    /** The owner's account is disabled, so nothing was bought. */
    ACCOUNT_DISABLED
}
