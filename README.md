# Security Assessment Platform 2.0

**통합 보안 진단 및 취약점 검증 자동화 플랫폼**

![Java](https://img.shields.io/badge/Java-17-ED8B00) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-6DB33F) ![React](https://img.shields.io/badge/React-19-61DAFB) ![TypeScript](https://img.shields.io/badge/TypeScript-5.9-3178C6) ![Gradle](https://img.shields.io/badge/Gradle-8.13-02303A)

모의해킹 및 소스코드 진단 실무에서 경험한 반복적인 도구 실행, 결과 취합, 업무 로직 검증 및 취약점 이행점검의 한계를 개선하기 위한 개인 보안 연구 프로젝트입니다.

기존 오픈소스 분석 도구를 공통 실행 엔진으로 통합하고, 도구별 탐지 결과의 정규화, 정책 기반 동적 검증, 조치 전후 비교, Java 바이트코드 기반 호출 경로 분석 및 Jazzer 기반 보안 속성 검증을 하나의 대시보드에서 관리합니다.

> **Project status** — AI 보조 개발 프로토타입. Windows 로컬 환경에서 주요 기능의 실행 및 결과 확인을 완료했습니다(2026.11.30–12.01). 실무 요구 정의, 설계 검토, 설정·오류 수정, 실행 검증 및 증적 정리를 수행했습니다. 모든 코드를 독립적으로 직접 작성했다는 의미는 아니며, 운영 배포용 제품이 아닙니다.

## 1. Execution highlights

| 검증 항목 | 실제 실행 결과 |
| --- | --- |
| 통합 보안 진단 | 5개 분석 도구 모두 정상 완료 |
| 결과 통합 | 원본 탐지 193건 → 후보 그룹 192개 |
| SBOM | 81개 컴포넌트 식별 |
| 업무 로직 기반 동적 검증 | 합성 테스트베드의 4개 정책 위반 관찰 |
| 자동 이행점검 | 4개 시나리오 FAIL → PASS (`RETEST_PASSED`) |
| Reachability | 35 Classes · 344 Methods · 815 Call Edges, 2-edge 호출 경로 확인 |
| Jazzer | Baseline 반례 파일 생성 · Fixed 1,078,732회 실행, 정책 위반 미관찰 |
| 자동 보고서 | Markdown 진단 보고서 및 조치 전후 근거 생성 확인 |

*측정값은 해당 로컬 실행의 관측 결과입니다. 원본 탐지·후보 그룹은 확정 취약점 수가 아니며, Fuzzing 실행 횟수는 고유 입력 수 또는 안전성 증명을 의미하지 않습니다.*

## 2. Motivation

| 기존 진단 업무의 한계 | 구현 방향 |
| --- | --- |
| 도구별 개별 실행과 수동 결과 취합 | 공통 실행 인터페이스, 실행 이력·증적 관리 |
| 서로 다른 출력 형식 및 중복 탐지 | JSON·SARIF·XML 파싱, 공통 Finding 모델, 보수적 후보 그룹화 |
| 일반 스캐너의 업무별 인증·인가 정책 판단 한계 | 정상 접근 대조군과 비인가 접근을 비교하는 시나리오 검증 |
| 반복적인 수동 이행점검 | 동일 조건 재실행 및 조치 전후 결과 비교 |
| 탐지 결과만으로 실제 실행 경로 판단 곤란 | Java Bytecode 기반 Call Graph 및 BFS 경로 탐색 |
| 제한된 수동 입력값 검증 | Jazzer Coverage-guided Fuzzing 및 독립 정책 Oracle |

## 3. System architecture

```mermaid
flowchart TD
    UI[React / TypeScript Dashboard] --> API[Spring Boot REST API]
    API --> SCAN[Scan Engine]
    API --> FIND[Finding Engine]
    API --> POLICY[Policy Engine]
    API --> REACH[Reachability Engine]
    API --> REPORT[Remediation / Markdown Report]
    API --> FUZZVIEW[Jazzer Results Viewer]
    SCAN --> SAST[Semgrep / CodeQL / SpotBugs]
    SCAN --> SYFT[Syft SBOM]
    SYFT --> GRYPE[Grype SCA]
    SAST --> STORE[(Local Workspace)]
    GRYPE --> STORE
    SYFT --> STORE
    STORE --> FIND
    STORE --> REACH
    POLICY --> LAB[Local Policy Lab]
    POLICY --> STORE
    REACH --> STORE
    STORE --> REPORT
    FUZ[Jazzer CLI / Gradle] --> FIXTURE[Synthetic Filename Policy]
    FUZ --> STORE
    STORE --> FUZZVIEW
```

| 분석·실험 대상 | 역할 |
| --- | --- |
| Calendar Application | 기존 Spring Boot 일정관리 애플리케이션. SAST, SBOM/SCA 및 JAR 기반 Reachability 분석 대상 |
| Local Policy Lab | 별도 합성 HTTP 서버. 인증·인가·세션 정책 및 조치 전후 비교 실험 대상 |
| Filename Policy Lab | 실제 파일 I/O가 없는 합성 Java 함수. Jazzer 보안 속성 검증 대상 |

플랫폼 엔진과 진단 대상을 분리하여 설계했습니다. 현재 등록된 정적 분석 대상은 Calendar이며, 다른 프로젝트 등록·검증의 일반화는 향후 확장 범위입니다.

## 4. Core features & verification

### 4.1 통합 보안 진단 자동 실행

- `SecurityScanner` 인터페이스와 `ProcessRunner`(Java `ProcessBuilder`) 기반 공통 실행 구조
- 타임아웃, 종료 코드, 원본 stdout/stderr, 실행 시간 및 분석 상태 관리
- Syft SBOM 생성 후 검증된 SBOM을 Grype에 전달하는 의존 실행 구조
- 개별 도구 실패·미실행·불완전 상태 구분 및 원본 결과 보존
- SpotBugs의 결함 발견 전용 종료 코드 1과 클래스 누락·분석 오류 플래그(2·4) 구분

**Windows 실행 결과 — 2026.11.30**

| 유형 | 도구 | 원본 결과 | 소요시간 | 상태 |
| --- | --- | ---: | ---: | --- |
| SAST | Semgrep | 4 | 30.8s | COMPLETED |
| SBOM | Syft | 81개 컴포넌트 | 84.4s | COMPLETED |
| SCA | Grype | 163 | 299.4s | COMPLETED |
| SAST | CodeQL | 4 | 324.5s | COMPLETED |
| SAST | SpotBugs / FindSecBugs | 22 | 50.1s | COMPLETED |

![Security Scan 실제 실행 결과](security-platform/docs/images/security-scan.png)

FindSecBugs 1.14.0 변경 및 SpotBugs 상태 판정 로직 개선 이후 기존 불완전 상태에서 분석 완료 상태로 변경됨을 확인했습니다. 위 시간은 도구별 측정값이며 전체 실행 시간이나 개선율을 의미하지 않습니다. CodeQL은 Java no-build 방식으로 실행되었으며 정확도 한계가 있습니다.

### 4.2 분석 결과 통합 및 신뢰성 관리

JSON(Semgrep, Syft, Grype), SARIF(CodeQL), XML(SpotBugs)을 파싱하여 원본 근거와 정규화된 후보 정보를 관리합니다.

- SAST 후보 그룹화: 선언된 분석 범위 내 정규화 파일 경로 + 정확한 시작 라인 + 단일 명시 CWE
- SCA 후보 그룹화: PURL + 버전 + 취약점 ID
- 조건이 불충분한 결과는 별도 후보로 유지
- 원본 도구·위치·근거 및 검토 상태 관리, 증거 변경 시 이전 검토 결과의 무조건 승계 방지

![Findings 결과 가져오기 및 후보 그룹](security-platform/docs/images/findings-summary.png)

| 검증 지표 | 결과 |
| --- | ---: |
| SAST/SCA 원본 탐지 | 193 |
| 통합 후보 그룹 | 192 |
| 그룹화 차이 | 1 |
| SBOM 컴포넌트(별도 집계) | 81 |
| 도구별 원본/파싱 건수 일치 | 5/5 |

중복 후보 그룹화는 동일 원인 확정이나 오탐 제거가 아닙니다. 정·오탐은 분석자의 검토가 필요하며 미탐은 자동 산정하지 않습니다. 수동 검토 저장 기능의 최종 통합 실행 검증은 별도 과제입니다.

### 4.3 업무 로직 기반 동적 보안 검증 및 자동 이행점검

Java `HttpClient` 기반 정책 검증 엔진과 설정 파일 기반 시나리오를 구현했습니다. 권한 있는 정상 사용자의 접근(positive control)을 확인하고, 비인가 접근의 HTTP 상태와 합성 보호 데이터 식별 마커, 차단 여부를 비교합니다.

| 상태 | 판정 의미 |
| --- | --- |
| PASS | 정상 대조 성공 및 비인가 접근 명시적 차단, 보호 마커 미포함 |
| FAIL | 비인가 응답에서 합성 보호 데이터 식별 등 정책 위반 관찰 |
| INCONCLUSIVE | 대조 실패 또는 모호한 결과로 판정 불가 |

**실측 결과 — Local Policy Lab, 2026.11.30**

| 시나리오 | CWE | 조치 전 | 조치 후 | 비교 결과 |
| --- | --- | --- | --- | --- |
| 비로그인 접근 | CWE-306 | FAIL / 200 | PASS / 401 | RETEST_PASSED |
| 리소스 소유권(IDOR) | CWE-639 | FAIL / 200 | PASS / 403 | RETEST_PASSED |
| 관리자 접근 권한 | CWE-862 | FAIL / 200 | PASS / 403 | RETEST_PASSED |
| 로그아웃 후 기존 세션 | CWE-613 | FAIL / 200 | PASS / 401 | RETEST_PASSED |

![Remediation 조치 전후 비교](security-platform/docs/images/remediation.png)

IDOR 실험에서 정상 사용자 B의 본인 데이터 조회는 HTTP 200으로 유지되었으며, 비인가 사용자 A의 동일 리소스 조회는 조치 전 HTTP 200 및 마커 식별에서 조치 후 HTTP 403 및 마커 미식별로 변경되었습니다.

이행점검은 동일 대상·설정·시나리오와 서로 다른 버전 레이블, 실행 순서를 검증합니다. 버전 레이블은 운영자가 부여하며 실제 커밋이나 코드 변경 자체를 증명하지 않습니다. 위 결과는 Calendar가 아닌 별도 합성 서버의 vulnerable/fixed 모드 실험입니다.

### 4.4 Java Bytecode 기반 Reachability

컴파일된 Spring Boot JAR의 `BOOT-INF/classes`를 대상으로 `javap -p -c -s`를 이용하여 선언된 메서드 호출 관계를 추출합니다. 대상 애플리케이션 코드를 실행하지 않으며, 메서드 이름과 JVM Descriptor를 사용하여 오버로딩을 구분합니다.

```text
Spring Boot JAR (SHA-256)
    → Bytecode / invoke opcode / offset 추출
    → Directed Call Graph (adjacency list)
    → BFS (Queue / visited / parent)
    → 최단 선언 호출 경로 복원 또는 UNKNOWN
```

**Calendar JAR 실측 — 2026.11.30:** 35 classes, 344 methods, 815 call edges, 미해석 `invokedynamic` 30개.

![Call Graph 분석 지표](security-platform/docs/images/reachability-metrics.png)

```text
AdminController.fileCheck(String)
    │ invokevirtual · offset 15
    ▼
AdminService.fileCheck(String)
    │ invokevirtual · offset 19
    ▼
java.lang.Runtime.exec(String)
```

![실제 BFS 호출 경로](security-platform/docs/images/reachability-path.png)

| Entry | Sink | 판정 |
| --- | --- | --- |
| `AdminController.fileCheck()` | `Runtime.exec(String)` | UNKNOWN |
| `AdminController.fileCheck(String)` | `Runtime.exec(String)` | REACHABLE (2 edges) |

분석 결과와 JAR SHA-256, 호출 opcode 및 bytecode offset을 JSON 증적으로 저장합니다.

**분석 범위:** 선언 호출 관계 기반 MVP입니다. 라이브러리 전체 메서드 본문, 동적 디스패치, Reflection, 프레임워크 연결 및 `invokedynamic` 대상은 해석하지 않습니다. 경로 미발견은 도달 불가 증명이 아니므로 `UNKNOWN`으로 표시합니다. 실제 공격자 입력의 전달, 실행 조건 및 Exploitability는 별도 분석이 필요합니다. CVE-to-method 자동 매핑이나 명령어 삽입 취약점 확정 기능이 아닙니다.

### 4.5 Jazzer 기반 보안 속성 검증

합성 파일명 검증 함수의 반환 결과를 독립 정책 Oracle(`expected`)과 비교하는 Fuzz Target을 구성했습니다. 정책 불일치는 `AssertionError`로 처리하고 원본 로그, 반례 파일 및 실행 결과 JSON을 저장합니다.

- Jazzer 0.30.0 · JDK 17 · Windows x64
- 동일 초기 seed corpus(알려진 반례 포함), random seed 12345, 각 모드 fuzz budget 15초, 최대 입력 길이 128 bytes
- Baseline과 Fixed를 별도 프로세스로 실행; 대시보드는 저장된 실제 실행 결과 조회

**실측 결과 — 2026.12.01**

| 항목 | Baseline | Fixed |
| --- | --- | --- |
| 상태 | POLICY_VIOLATION | NO_VIOLATION_OBSERVED |
| 종료 코드 | 77 | 0 |
| 전체 실행 측정 시간 | 4.340s | 20.312s |
| 실행 횟수(로그 기준) | 미확인 | 1,078,732 |
| 반례 artifact | 생성 | 없음 |

![Jazzer 실제 실행 결과](security-platform/docs/images/jazzer.png)

15초는 fuzz budget이며 전체 프로세스 측정 시간과 다를 수 있습니다. 알려진 반례를 제공한 합성 실험으로, 실제 Calendar 취약점이나 신규 CVE를 발견한 것이 아닙니다. 위반 미관찰은 제한된 실험 조건에서의 결과이며 안전성 증명이 아닙니다.

### 4.6 자동 보고서 생성

분석 및 검증 이력, 시나리오 정의 CWE·위치·권고사항, HTTP 상태 및 식별 마커, 조치 전후 비교 근거를 Markdown으로 출력합니다. 위험도는 자동 확정하지 않고 `UNRATED`로 유지합니다.

![Markdown 진단 보고서 실제 출력](security-platform/docs/images/report.png)

Calendar 정적 분석과 Local Policy Lab 동적 검증은 대상 ID가 달라 하나의 대상 보고서로 병합하지 않았습니다. 실제 검증에서는 동적 정책 보고서 생성 및 4개 이행점검 결과의 기록을 확인했습니다. 동일 대상의 정적·동적 결합 보고서 실행 검증은 별도 과제입니다.

## 5. Technology stack

| 영역 | 기술 |
| --- | --- |
| Platform Backend | Java 17, Spring Boot 3.4.3, Gradle |
| Frontend | React 19, TypeScript 5.9, Vite 7 |
| Calendar Application | Spring Boot, Spring Security, Thymeleaf, MyBatis, JPA, MySQL |
| SAST | Semgrep, CodeQL, SpotBugs 4.8.6, FindSecBugs 1.14.0 |
| SBOM / SCA | Syft(CycloneDX JSON), Grype |
| Dynamic Verification | Java HttpClient, Properties 기반 시나리오 |
| Reachability | JDK javap, JVM Method Descriptor, Call Graph, BFS |
| Fuzzing | Jazzer 0.30.0 |
| Evidence | JSON, SARIF, XML, Markdown, SHA-256 |

## 6. Project structure

```text
sec-assess/
├── src/                          # Calendar 소스코드 (분석 대상)
├── ai-server/                    # 기존 Calendar 관련 Python 코드
├── gradle/wrapper/               # Gradle Wrapper
├── gradlew.bat
├── build.gradle                  # Calendar 빌드 설정
└── security-platform/
    ├── backend/                  # Spring Boot REST API / 분석 엔진
    │   └── src/main/java/com/security/platform/
    │       ├── scan/             # 외부 도구 실행 및 상태 관리
    │       ├── finding/          # 결과 파싱 및 후보 그룹화
    │       ├── verification/     # 보안 정책 검증
    │       ├── remediation/      # 동일 조건 재검증 비교
    │       ├── research/         # Bytecode Call Graph / BFS / Fuzz 결과 조회
    │       └── report/           # Markdown 보고서
    ├── frontend/                 # React 대시보드
    ├── labs/
    │   ├── local-policy/         # 합성 HTTP 서버
    │   └── fuzzing/              # Jazzer Fuzz Targets
    ├── scenarios/                # 정책 검증 시나리오
    ├── docs/                     # 실행 가이드 및 검증 기록
    └── workspace/                # 로컬 실행 증적 (Git 제외)
```

| 핵심 구현 | 소스코드 |
| --- | --- |
| 공통 프로세스 실행 | `ProcessRunner.java`, `SecurityScanner.java`, `ScanService.java` |
| 분석 상태 판정 | `SpotBugsExit.java`, `LocalScanners.java` |
| 결과 통합 | `ReportParser.java`, `FindingGrouper.java` |
| 동적 검증 및 이행점검 | `PolicyEngine.java`, `RetestComparison.java`, `local-policy.properties` |
| 호출 관계 추출 및 BFS | `JarCallGraph.java`, `CallGraph.java` |
| Fuzz Target 및 정책 | `FilenamePolicy.java`, `BaselineFuzz.java`, `FixedFuzz.java` |
| 보고서 | `MarkdownReport.java` |

## 7. Quick start (Windows / PowerShell)

### Requirements

- JDK 17, Node.js(Vite 7 지원 버전), npm, Gradle Wrapper 8.13
- Semgrep, Syft, Grype 설치 및 실행 경로 등록
- CodeQL CLI 및 Java query pack (선택, 사용권한이 허용되는 대상에 한함)
- Calendar 빌드 의존성 및 Jazzer 다운로드를 위한 네트워크 연결
- Calendar 자체 웹 서비스까지 실행하려면 별도 MySQL 및 환경 설정 필요; 아래 플랫폼 데모에는 Calendar 서버나 DB를 실행할 필요 없음

저장소 루트(`sec-assess`)에서 실행합니다. 기존 Calendar `build.gradle`의 FindSecBugs 의존성은 1.14.0으로 설정합니다. 포트는 모두 로컬 실습용입니다.

**Terminal 1 — Local Policy Lab (8091)**

```powershell
java .\security-platform\labs\local-policy\LocalPolicyLab.java vulnerable
```

**Terminal 2 — Backend (8080)**

```powershell
$env:SEMGREP_EXE = (Get-Command semgrep.exe -CommandType Application).Source
$env:SYFT_EXE = (Get-Command syft.exe -CommandType Application).Source
$env:GRYPE_EXE = (Get-Command grype.exe -CommandType Application).Source

# CodeQL 사용권한이 있는 경우에만 실제 설치 경로와 활성화 설정 지정
# $env:CODEQL_EXE = 'C:\tools\codeql\codeql.exe'
# $env:ASSESSMENT_CODEQL_ENABLED = 'true'

# 아래는 합성 실습 전용 값이며 실제 계정 정보가 아님
$env:ASSESSMENT_VERIFICATION_ENABLED = 'true'
$env:LAB_A_PASSWORD = 'fixture-a-only'
$env:LAB_B_PASSWORD = 'fixture-b-only'
$env:LAB_ADMIN_PASSWORD = 'fixture-admin-only'

.\gradlew.bat -p security-platform\backend clean test
# 테스트 성공 확인 후 실행
.\gradlew.bat -p security-platform\backend bootRun
```

**Terminal 3 — Frontend (5173)**

```powershell
cd security-platform\frontend
npm install
npm run build
npm run dev
```

브라우저에서 `http://127.0.0.1:5173`에 접속합니다.

### Demo workflow

1. **Security Scan** → 분석 실행 → 완료된 실행 이력 확인. CodeQL 미활성화 시 해당 도구는 미실행으로 표시됩니다.
2. **Findings / SBOM & CVE** → 분석 이력 선택 → 원본 결과 파싱 및 후보 확인.
3. **Dynamic Verification** → vulnerable 모드에서 `baseline` 레이블로 검증.
4. Terminal 1만 종료하고 `java .\security-platform\labs\local-policy\LocalPolicyLab.java fixed` 실행 → `patched` 레이블로 검증 → **Remediation**에서 두 이력 비교.
5. **Reachability** → Syft 성공 이력 선택 → Call Graph 생성 → Entry `AdminController#fileCheck(Ljava/lang/String;)` 및 Sink `java.lang.Runtime#exec(Ljava/lang/String;)` 선택 → BFS 도달 경로 분석.
6. **Jazzer Fuzzing** → 저장소 루트의 별도 Terminal에서 아래 명령 실행 후 대시보드 결과 새로고침.

   ```powershell
   .\gradlew.bat -p security-platform\labs\fuzzing fuzzCompare --console=plain
   ```

7. **Reports** → baseline / patched 선택 → 정적 이력 포함하지 않음 → Markdown 다운로드.

상세 절차: [Submission runbook](security-platform/docs/SUBMISSION-RUNBOOK.md). 패키징 단계 검증 및 당시 환경 제약은 [Validation](security-platform/docs/VALIDATION.md)에 기록되어 있습니다. 위 2026.11.30–12.01 측정값은 이후 Windows에서 확인한 결과입니다.

## 8. Scope & future work

현재 MVP는 도구 실행 및 결과 관리, 합성 정책 검증, 선언 호출 관계 기반 경로 탐색과 합성 함수 Fuzzing을 지원합니다. 다음 항목은 연구 및 확장 계획이며 현재 구현 완료를 의미하지 않습니다.

- 라이브러리 내부 호출 및 동적 디스패치 분석 고도화
- Data Flow / Taint Analysis 및 CVE-to-method mapping
- 인증·권한·설정·실행 조건을 고려한 Exploitability 분석
- VEX 상태 및 justification 평가, CVSS·EPSS 기반 위험도 연구
- 다양한 진단 대상 및 업무 시나리오 확장, CI/CD 연계 및 성능 비교

## 9. Security notice

본 저장소는 교육·연구 목적의 로컬 보안 실습 프로젝트입니다. Calendar 및 합성 테스트베드에는 의도적으로 취약한 구현과 의존성이 포함될 수 있으므로 운영 환경에 배포하거나 외부 네트워크에 노출하지 않습니다. 본인 소유 또는 명시적으로 허가된 대상에만 분석을 수행합니다. 신뢰할 수 없는 프로젝트의 Gradle 빌드 스크립트를 실행하지 않습니다.

실제 계정·비밀번호·API Key·토큰, 운영 데이터, DB 덤프, 원본 분석 로그 및 `workspace` 결과는 공개 저장소에 포함하지 않습니다. CodeQL 등 외부 도구는 각각의 라이선스 및 이용 조건을 준수합니다. 제공된 화면은 로컬 실험 증적입니다.
