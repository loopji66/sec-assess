# Security Assessment Platform 2.0 — submission MVP

Independent local assessment platform. Calendar is a registered target, not the platform itself.

* P01–P03: dashboard, real Semgrep/Syft/Grype/CodeQL/SpotBugs execution, normalized findings and candidate grouping.
* P04–P06: synthetic loopback policy lab, expected-vs-observed authentication/authorization/session checks, retest comparison and Markdown report.
* P07: Spring Boot application-bytecode call graph (`javap -p -c -s`), descriptor-qualified directed edges and BFS shortest declared-call path, per-run evidence JSON.
* P10 MVP: standalone Jazzer 0.30.0, two synthetic filename-policy targets, seeded counterexample and bounded fixed revision experiment; persisted raw logs and result JSON.
* SpotBugs: findings-only exit 1 is not an analysis error; bits 2 and 4, unknown bits, Gradle failure and XML errors still indicate incomplete analysis.

## Quick start (Windows, PowerShell)

See [SUBMISSION-RUNBOOK.md](docs/SUBMISSION-RUNBOOK.md). Use the original Calendar root's `gradlew.bat`. Do not delete `workspace`. CodeQL is opt-in only where the license permits. Keep local test and scan outputs private; do not expose ports outside loopback.

## Boundaries

The project is an AI-assisted prototype. The graph is not a whole-program or exploitability engine. CVE-to-vulnerable-method mapping, full Data Flow, VEX, AI analyst, real incident analysis and exploitability verdicts are not implemented. The fuzzing policy is synthetic, not the original Calendar upload implementation. P04 uses a separate synthetic HTTP server. P06 reports for that server cannot include static scans for a different target ID; retain separate artifacts. No claims of novel vulnerability discovery or production readiness.

## Verification

Initial packaging validation and environment limitations are documented in [VALIDATION.md](docs/VALIDATION.md).



Subsequent Windows execution and verification were completed on November 30–December 1, 2026. See the main project README for observed results, screenshots, experimental conditions, and analysis limitations.



Prior development-stage documentation remains in docs/ for reference.

