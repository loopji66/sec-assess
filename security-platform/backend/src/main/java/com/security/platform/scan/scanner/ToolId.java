package com.security.platform.scan.scanner;

import java.util.Locale;

public enum ToolId {
    SEMGREP, SYFT, GRYPE, CODEQL, SPOTBUGS;

    public String directoryName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
