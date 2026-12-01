package com.security.platform.scan;

import com.security.platform.scan.scanner.ToolId;
import com.security.platform.scan.target.AnalysisTarget;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;

/** One scan run, shared across scanners. Constructed by trusted backend code. */
public final class ScanContext {
    private final UUID scanId;
    private final AnalysisTarget target;
    private final Path runDirectory;

    private ScanContext(UUID scanId, AnalysisTarget target, Path runDirectory) {
        this.scanId = scanId;
        this.target = target;
        this.runDirectory = runDirectory;
    }

    public static ScanContext create(AnalysisTarget target, Path workspace) throws IOException {
        Objects.requireNonNull(target);
        Path root = Objects.requireNonNull(workspace).toRealPath();
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("Workspace must be an existing directory");
        }
        for (Path source : target.sourcePaths()) {
            if (root.startsWith(source) || source.startsWith(root)) {
                throw new IllegalArgumentException("Workspace and source scope must not overlap");
            }
        }
        UUID id = UUID.randomUUID();
        Path run = Files.createDirectory(root.resolve(id.toString()));
        return new ScanContext(id, target, run);
    }

    public UUID scanId() { return scanId; }
    public AnalysisTarget target() { return target; }
    public Path runDirectory() { return runDirectory; }

    // Only a fixed enum can supply the tool folder name. No arbitrary path input.
    public Path toolDirectory(ToolId tool) {
        return runDirectory.resolve(Objects.requireNonNull(tool).directoryName());
    }
}
