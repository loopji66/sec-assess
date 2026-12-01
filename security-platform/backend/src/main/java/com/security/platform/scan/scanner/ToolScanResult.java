package com.security.platform.scan.scanner;

import com.security.platform.scan.execution.ProcessRunner;

import java.util.Objects;

/** Tool outcome, not a vulnerability verdict. Raw execution evidence may be absent. */
public record ToolScanResult(
        ToolId tool,
        Status status,
        ProcessRunner.Result execution,
        String message) {

    public enum Status { COMPLETED, PARTIAL, FAILED, TIMED_OUT, NOT_RUN }

    public ToolScanResult {
        Objects.requireNonNull(tool);
        Objects.requireNonNull(status);
        Objects.requireNonNull(message);
        if (status == Status.NOT_RUN && execution != null) {
            throw new IllegalArgumentException("NOT_RUN cannot have execution evidence");
        }
        if ((status == Status.COMPLETED || status == Status.PARTIAL)
                && (execution == null || execution.status() != ProcessRunner.Status.EXITED)) {
            throw new IllegalArgumentException("Completed/partial analysis requires an exited process");
        }
        if (status == Status.TIMED_OUT
                && (execution == null || execution.status() != ProcessRunner.Status.TIMED_OUT)) {
            throw new IllegalArgumentException("Timeout requires timeout evidence");
        }
        if (execution != null && execution.status() == ProcessRunner.Status.TIMED_OUT
                && status != Status.TIMED_OUT) {
            throw new IllegalArgumentException("Timeout evidence must be preserved");
        }
    }
}
