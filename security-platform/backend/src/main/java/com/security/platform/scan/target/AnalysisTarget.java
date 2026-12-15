package com.security.platform.scan.target;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A locally registered source target. Not a public API request model. */
public final class AnalysisTarget {
    private final String id;
    private final String name;
    private final Path root;
    private final List<Path> sourcePaths;

    private AnalysisTarget(String id, String name, Path root, List<Path> sourcePaths) {
        this.id = id;
        this.name = name;
        this.root = root;
        this.sourcePaths = List.copyOf(sourcePaths);
    }

    public static AnalysisTarget register(String id, String name, Path root,
                                          List<Path> relativeSources) throws IOException {
        if (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,63}")) {
            throw new IllegalArgumentException("Invalid target ID");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Target name is required");
        }
        Path realRoot = Objects.requireNonNull(root).toRealPath();
        if (!Files.isDirectory(realRoot)) {
            throw new IllegalArgumentException("Target root must be a directory");
        }
        if (relativeSources == null || relativeSources.isEmpty()) {
            throw new IllegalArgumentException("Explicit source scope is required");
        }
        List<Path> sources = new ArrayList<>();
        for (Path relative : relativeSources) {
            Objects.requireNonNull(relative);
            if (relative.isAbsolute() || relative.getRoot() != null) {
                throw new IllegalArgumentException("Source path must be relative");
            }
            // Reject traversal even if normalization would return inside the root.
            for (Path part : relative) {
                if (part.toString().equals("..")) {
                    throw new IllegalArgumentException("Parent traversal is not allowed");
                }
            }
            Path source = realRoot.resolve(relative).toRealPath();
            if (!source.startsWith(realRoot) || source.equals(realRoot)) {
                throw new IllegalArgumentException("Source must be inside the target root");
            }
            if (!Files.isDirectory(source) && !Files.isRegularFile(source)) {
                throw new IllegalArgumentException("Source must be a directory or regular file");
            }
            if (!sources.contains(source)) {
                sources.add(source);
            }
        }
        return new AnalysisTarget(id, name, realRoot, sources);
    }

    public String id() { return id; }
    public String name() { return name; }
    public Path root() { return root; }
    public List<Path> sourcePaths() { return sourcePaths; }
}
