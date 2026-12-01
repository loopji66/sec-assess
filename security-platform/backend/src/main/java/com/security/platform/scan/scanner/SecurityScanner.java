package com.security.platform.scan.scanner;

import com.security.platform.scan.ScanContext;

import java.io.IOException;

/** Implementations own tool-specific arguments and result interpretation. */
public interface SecurityScanner {
    ToolId tool();

    ToolScanResult scan(ScanContext context) throws IOException, InterruptedException;
}
