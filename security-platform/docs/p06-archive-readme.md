# Security Assessment Platform 2.0 — P06

Independent local security assessment platform. Calendar is only the initially configured target; its source and database are not changed by this package. Existing P01/P02 files are included so this package can replace the previous platform source. Stop the backend and frontend before overwriting; back up locally customized configuration. Existing workspace files are not included except `.gitkeep`.

## Windows execution (from the existing target root)

1. Extract ZIP into `C:\dev\sec-assess` so that `security-platform/backend` and `security-platform/frontend` exist directly beneath it. Overwrite platform files. Do not overwrite target application files (none are in this archive).
2. Backend PowerShell terminal:

```powershell
.\gradlew.bat -p security-platform\backend clean test
.\gradlew.bat -p security-platform\backend bootRun
```

3. Separate frontend terminal:

```powershell
cd C:\dev\sec-assess\security-platform\frontend
npm install
npm run build
npm run dev
```

Open http://127.0.0.1:5173 and press `분석 실행`. One run at a time. The UI refreshes every two seconds; tool state changes at tool boundaries. A successful HTTP 202 means queued/accepted, not scan success. The previous HTTP 501 placeholder is removed.

## CodeQL (license-dependent)

CodeQL is implemented but disabled by default. Only enable if your use and target are permitted by the applicable CodeQL terms/license. Before `bootRun`, in the same PowerShell terminal:

```powershell
$env:ASSESSMENT_CODEQL_ENABLED = 'true'
.\gradlew.bat -p security-platform\backend bootRun
```

Uses Java no-build extraction scoped to the configured Java source directory, with `java-code-scanning.qls`; no-build extraction without project dependency metadata may miss resolution and flows. CLI/extractor/packs checked during run. No claim of reachability, exploitability, or exhaustive coverage.

## P02 implemented source

- `ProcessRunner`: external process, stdout/stderr files, exit code, timeout, duration.
- `AnalysisTarget`, `ScanContext`, `SecurityScanner`, `ToolScanResult`: target/scope and tool contract.
- `LocalScanners`: actual tool execution in this order:
  - Semgrep: version and `scan --config p/default --metrics=off --json`, only configured source paths.
  - Syft: version, fresh Gradle `bootJar` in this run's directory, CycloneDX JSON from that JAR. Existing JARs are not reused.
  - Grype: version, DB status and scan of this run's successfully validated Syft SBOM. If Syft fails, skip Grype. JSON is preserved from stdout.
  - CodeQL: version, languages/packs, new database, SARIF output, if enabled.
  - SpotBugs: Gradle wrapper version and `spotbugsMain` with a bundled init script that enables fresh XML output. FindSecBugs comes from the trusted target's own Gradle plugin dependencies. XML missing classes/errors or analysis exit flags cause PARTIAL instead of an assumed success. Gradle version is not SpotBugs version; analyzer version is in XML/build settings.
- `ArtifactChecks`: structural validation and raw counts for JSON/SARIF/XML. Counts are raw matches, not unique or validated vulnerabilities. A successful scan is not a proof of security. P03 imports these raw artifacts; P04 dynamic verification is separate from static artifacts.
- `ScanService`: single background worker, status tracking, separate run directories, manifest/history persistence. An interrupted run is displayed as interrupted on restart. Latest 100 manifests shown; older files retained. No cancel API or per-step live progress yet.
- `ScanController`: POST /api/scans (requires `X-Assessment-Action: local-scan`), GET /api/scans, GET /api/scans/{id}, GET /api/scans/target. No arbitrary command or target path from browser requests.
- UI: scan button, tool statuses, raw counts, durations, exit codes, version/log paths and history. Findings and SBOM & CVE are available in P03; future modules remain explicitly NOT_IMPLEMENTED.

## Configuration / trust boundaries

`backend/src/main/resources/application.properties` contains the example local target registration. `ASSESSMENT_TARGET_ROOT`, `ASSESSMENT_WORKSPACE`, tool executable variables (`SEMGREP_EXE`, `SYFT_EXE`, `GRYPE_EXE`, `CODEQL_EXE`) override paths; Windows tools need actual .exe binaries rather than PowerShell aliases. Adjust source list and Java root for other trusted projects. `platform.target.trusted-build` must be true only for your own trusted Gradle project: Gradle build scripts execute code. Syft/SpotBugs require a trusted Spring Boot Gradle target with wrapper, bootJar and SpotBugs plugin; other build systems need adapters. Semgrep rule registry, Gradle dependencies, CodeQL dependencies and Grype database may require network. No source upload requested; Semgrep metrics disabled. This is a localhost-only development platform, not a sandbox, authenticated service or production deployment. Processes inherit the backend environment; do not put application secrets in it. Restrict local access, do not analyze untrusted code, and keep workspace logs private. Timeouts request process-tree termination but cannot guarantee all descendants are stopped. No log volume quotas or full symlink-tree containment. Workspace is excluded by platform .gitignore. Do not publish raw logs, JARs, databases, or screenshots with secrets. The initial target configuration does not require login for static scans.

## Evidence

`security-platform/workspace/<run-id>/manifest.json` contains tool status, raw count, durations and relative evidence paths; `target.json` contains the target settings at run start. `tool-summary.json` records per-step evidence; original reports and process logs are stored beneath each tool directory. The `manifest.json` is refreshed after each tool. Save an image of actual completed/partial scan results, actual run history and actual output files. Do not use estimated counts or assume that a tool's exit code proves a vulnerability. Capture the HTML Gradle test report separately.

## P02 original validation scope

Java 17 language compile of main sources against temporary Spring/Jackson interface stubs; real JDK smoke checks for target/run creation, stdout/stderr, nonzero exit, timeout, and SpotBugs XML error count; TypeScript TSX syntax transpile check. These are not full Spring/Jackson/React builds. Actual dependencies and Windows tool executables were unavailable in the authoring environment, so full Gradle/JUnit, Vite production build and real tool run are still pending. SpotBugs plugin init script and Windows CLI behavior must be verified on target machine. No actual vulnerability counts are supplied.

## P03 — Finding integration

Open **Findings** or **SBOM & CVE** after a recorded P02 scan finishes. P03 reads only recorded COMPLETED/PARTIAL artifacts for that run; existing P02 runs can be imported without rescanning. Failed/missing/unreadable artifacts are visible separately; no invented zero counts. `Findings` offers search, tool/severity/verdict/scope filters, candidate grouping, original record pointers, and manual review with a required reason for non-UNVERIFIED decisions. Reviews persist in `workspace/<run-id>/finding-reviews.json`. Reports are normalized on demand from immutable raw reports; no separate database or persistent normalized cache.

- `FindingModels`: observations, groups, components, coverage and independent review/scope fields.
- `ReportParser`: Semgrep JSON, CodeQL SARIF, SpotBugs XML (DOCTYPE/external entities disabled), Grype JSON, Syft CycloneDX JSON.
- `SourceLocations`: lexical mapping only. No arbitrary source file retrieval.
- `FindingGrouper`: SAST candidates grouped only with one explicit common CWE and identical normalized file/start line in declared scope; SCA groups require identical PURL, version and vulnerability ID. Original evidence remains accessible. Missing/ambiguous CWE or location stays separate. Grouping is heuristic, not proof of equivalent root cause.
- `FindingService` and `FindingController`: GET `/api/scans/{runId}/findings`, POST `/api/scans/{runId}/findings/{findingId}/review` with `X-Assessment-Action: local-review`. Manual decisions are per run/group, not automatically inherited across scans. Only local workspace artifacts at fixed paths are accepted. Max 64 MiB per imported artifact.

See `docs/p03.md` for severity, scope, limitations and validation instructions.

## P04–P06 — Local policy verification, retest and report

See [docs/p04-p06.md](docs/p04-p06.md) for the synthetic lab, exact Windows steps, Calendar optional configuration and limitations. Dynamic verification is disabled until explicitly enabled. The lab is independent of Calendar; no Calendar database or code is modified.
