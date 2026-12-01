package com.security.platform.scan;

import com.security.platform.scan.execution.ProcessRunner;
import com.security.platform.scan.scanner.SecurityScanner;
import com.security.platform.scan.scanner.ToolId;
import com.security.platform.scan.scanner.ToolScanResult;
import com.security.platform.scan.target.AnalysisTarget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScannerContractTest {
    @TempDir Path temp;

    private AnalysisTarget target(String id) throws IOException {
        Path root = Files.createDirectory(temp.resolve(id));
        Files.createDirectory(root.resolve("src"));
        return AnalysisTarget.register(id, "Demo " + id, root, List.of(Path.of("src")));
    }

    @Test void acceptsDifferentProjectsWithSameModel() throws IOException {
        AnalysisTarget first = target("first");
        AnalysisTarget second = target("second");
        assertNotEquals(first.root(), second.root());
        assertEquals(first.root().resolve("src"), first.sourcePaths().get(0));
        assertThrows(UnsupportedOperationException.class, () -> first.sourcePaths().clear());
    }

    @Test void rejectsTraversalAbsoluteAndWholeRootScopes() throws IOException {
        AnalysisTarget t = target("project");
        assertThrows(IllegalArgumentException.class, () -> AnalysisTarget.register(
                "bad", "Bad", t.root(), List.of(Path.of(".."))));
        assertThrows(IllegalArgumentException.class, () -> AnalysisTarget.register(
                "bad", "Bad", t.root(), List.of(t.root().resolve("src"))));
        assertThrows(IllegalArgumentException.class, () -> AnalysisTarget.register(
                "bad", "Bad", t.root(), List.of(Path.of("."))));
    }

    @Test void separatesRunsAndToolDirectories() throws IOException {
        AnalysisTarget t = target("project");
        Path workspace = Files.createDirectory(temp.resolve("workspace"));
        ScanContext first = ScanContext.create(t, workspace);
        ScanContext second = ScanContext.create(t, workspace);
        assertNotEquals(first.scanId(), second.scanId());
        assertNotEquals(first.runDirectory(), second.runDirectory());
        assertEquals(first.runDirectory().resolve("semgrep"), first.toolDirectory(ToolId.SEMGREP));
        assertNotEquals(first.toolDirectory(ToolId.SEMGREP), first.toolDirectory(ToolId.GRYPE));
        assertTrue(Files.isDirectory(first.runDirectory()));
    }

    @Test void rejectsWorkspaceInsideSourceScope() throws IOException {
        AnalysisTarget t = target("project");
        assertThrows(IllegalArgumentException.class, () -> ScanContext.create(t, t.sourcePaths().get(0)));
    }

    @Test void scannerContractCanReturnNotRunWithoutInventingEvidence() throws Exception {
        AnalysisTarget t = target("project");
        ScanContext context = ScanContext.create(t, Files.createDirectory(temp.resolve("workspace")));
        SecurityScanner stub = new SecurityScanner() {
            public ToolId tool() { return ToolId.SEMGREP; }
            public ToolScanResult scan(ScanContext ignored) {
                return new ToolScanResult(tool(), ToolScanResult.Status.NOT_RUN, null, "Test stub only");
            }
        };
        ToolScanResult result = stub.scan(context);
        assertEquals(ToolId.SEMGREP, result.tool());
        assertEquals(ToolScanResult.Status.NOT_RUN, result.status());
        assertNull(result.execution());
    }

    @Test void preservesTimeoutEvidenceAndRejectsUnsupportedCompletion() {
        ProcessRunner.Result timedOut = new ProcessRunner.Result(
                ProcessRunner.Status.TIMED_OUT, null, 1000, temp.resolve("out"), temp.resolve("err"));
        assertThrows(IllegalArgumentException.class, () -> new ToolScanResult(
                ToolId.SEMGREP, ToolScanResult.Status.COMPLETED, timedOut, "Invalid"));
        assertThrows(IllegalArgumentException.class, () -> new ToolScanResult(
                ToolId.SEMGREP, ToolScanResult.Status.COMPLETED, null, "Invalid"));
        assertEquals(timedOut, new ToolScanResult(ToolId.SEMGREP,
                ToolScanResult.Status.TIMED_OUT, timedOut, "Timeout").execution());
    }
}
