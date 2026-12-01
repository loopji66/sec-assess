package com.security.platform.finding;

import java.time.Instant;
import java.util.List;

/** Raw observations are immutable evidence, not verified vulnerability verdicts. */
public final class FindingModels {
    private FindingModels() {}
    public enum Severity { CRITICAL, HIGH, MEDIUM, LOW, INFO, UNKNOWN }
    public enum Verdict { UNVERIFIED, TRUE_POSITIVE, FALSE_POSITIVE, UNKNOWN }
    public enum Scope { IN_DECLARED_SCOPE, OUTSIDE_DECLARED_SCOPE, UNKNOWN, NOT_APPLICABLE }
    public record Observation(String tool, String category, String ruleId, String title, String description,
            List<String> cwes, Severity severity, String nativeSeverity, String originalLocation,
            String file, Integer line, Integer endLine, String component, String version, String purl,
            String vulnerabilityId, Scope scope, String artifact, String pointer) {}
    public record Component(String name, String version, String group, String purl, String bomRef,
            String type, String artifact, String pointer) {}
    public record Review(Verdict verdict, String note, Instant reviewedAt) {}
    public record Finding(String id, String category, String title, Severity severity, String grouping,
            List<Observation> evidence, Review review) {}
    public record Coverage(String tool, String scanStatus, String importStatus, Integer expectedCount,
            Integer importedCount, String artifact, String message) {}
    public record Report(String runId, String targetId, String scanStatus, String importStatus,
            Integer rawObservations, Integer candidateGroups, Integer groupedObservations,
            Integer componentCount, List<Coverage> coverage, List<Finding> findings, List<Component> components) {}
}
