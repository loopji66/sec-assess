# Security Assessment Platform 2.0

**통합 보안 진단 및 취약점 분석 자동화 플랫폼**

![Java](https://img.shields.io/badge/Java-17-ED8B00)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-6DB33F)
![React](https://img.shields.io/badge/React-19-61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-5.9-3178C6)

## 1. 프로젝트 개요

모의해킹 및 소스코드 진단 실무에서 경험한 반복적인 분석 도구 실행과 진단 결과 취합 업무를 개선하기 위한 개인 프로젝트입니다.

여러 오픈소스 보안 분석 도구를 하나의 플랫폼에서 실행하고, 서로 다른 형식의 분석 결과를 통합하여 관리할 수 있도록 구성했습니다.

Java 바이트코드 기반 호출 경로 분석을 통해 특정 메서드까지의 도달 가능성을 확인하는 기능을 추가했습니다.

## 2. 주요 실행 결과

| 검증 항목 | 실제 실행 결과 |
| --- | --- |
| 통합 보안 진단 | 5개 분석 도구 실행 완료 |
| 결과 통합 | 원본 탐지 193건 → 후보 그룹 192개 |
| SBOM | 81개 컴포넌트 식별 |
| Reachability | 35 Classes, 344 Methods, 815 Call Edges |
| 호출 경로 분석 | 2-edge 호출 경로 확인 |

위 수치는 2026년 11월 30일 Windows 로컬 환경에서 수행한 분석 결과입니다. 탐지 건수와 후보 그룹 수는 확정 취약점 수를 의미하지 않습니다.

## 3. 개발 배경

| 기존 업무의 한계 | 구현 방향 |
| --- | --- |
| 도구별 개별 실행 | 공통 분석 도구 실행 엔진 |
| 서로 다른 결과 형식 | 공통 Finding 모델 기반 결과 통합 |
| 중복 탐지 결과 | 보수적 후보 그룹화 |
| 오픈소스 의존성 관리 | SBOM 생성 및 CVE 정보 확인 |
| 탐지 결과만으로 호출 여부 판단 곤란 | Bytecode 기반 Reachability 분석 |

## 4. 시스템 아키텍처

```mermaid
flowchart TD
    UI[React / TypeScript Dashboard] --> API[Spring Boot REST API]
    API --> SCAN[Scan Engine]
    API --> FIND[Finding Engine]
    API --> REACH[Reachability Engine]

    SCAN --> SAST[Semgrep / CodeQL / SpotBugs]
    SCAN --> SYFT[Syft SBOM]
    SYFT --> GRYPE[Grype SCA]

    SAST --> STORE[(Local Workspace)]
    SYFT --> STORE
    GRYPE --> STORE

    STORE --> FIND
    STORE --> REACH
    REACH --> GRAPH[Call Graph / BFS]
```

플랫폼과 분석 대상을 분리하여 구성했으며, 현재 분석 대상은 Java 기반 Calendar 애플리케이션입니다.

## 5. 주요 기능

### 5.1 통합 보안 진단 자동화

Java ProcessBuilder 기반 공통 실행 구조를 통해 외부 분석 도구를 실행하고, 실행 상태와 원본 결과를 관리합니다.

- 공통 SecurityScanner 인터페이스
- 실행 시간, 종료 코드, 타임아웃 관리
- 분석 도구별 원본 결과 및 실행 이력 저장
- Syft SBOM 생성 후 Grype 분석 연계
- 도구별 성공, 실패, 불완전 상태 구분

| 유형 | 도구 | 원본 결과 | 실행 시간 | 상태 |
| --- | --- | ---: | ---: | --- |
| SAST | Semgrep | 4 | 30.8s | COMPLETED |
| SBOM | Syft | 81개 | 84.4s | COMPLETED |
| SCA | Grype | 163 | 299.4s | COMPLETED |
| SAST | CodeQL | 4 | 324.5s | COMPLETED |
| SAST | SpotBugs / FindSecBugs | 22 | 50.1s | COMPLETED |

![Security Scan](security-platform/docs/images/security-scan.png)

위 시간은 도구별 측정값이며 전체 실행 시간이나 성능 개선율을 의미하지 않습니다.

### 5.2 분석 결과 통합

도구별 JSON, SARIF, XML 결과를 파싱하여 공통 Finding 모델로 변환합니다.

- SAST: 파일 경로, 시작 라인, 명시된 CWE 기반 후보 그룹화
- SCA: PURL, 버전, 취약점 ID 기반 후보 그룹화
- 그룹화 조건이 불충분한 결과는 별도 후보로 유지
- 원본 분석 결과 및 근거 정보 관리

| 검증 지표 | 결과 |
| --- | ---: |
| SAST/SCA 원본 탐지 | 193 |
| 통합 후보 그룹 | 192 |
| SBOM 컴포넌트 | 81 |
| 도구별 원본/파싱 건수 일치 | 5/5 |

![Findings](security-platform/docs/images/findings-summary.png)

후보 그룹화는 동일 취약점 확정이나 오탐 제거를 의미하지 않습니다. 최종 정·오탐 판단은 분석자의 검토가 필요합니다.

### 5.3 SBOM 및 CVE 관리

Syft를 이용하여 애플리케이션의 소프트웨어 구성요소를 식별하고, Grype를 통해 알려진 의존성 취약점을 확인합니다.

- CycloneDX JSON 기반 SBOM 생성
- 컴포넌트명, 버전 및 PURL 확인
- 알려진 CVE 정보 및 분석 결과 관리
- SBOM 컴포넌트와 취약점 탐지 결과 구분

### 5.4 Java Bytecode 기반 Reachability

Spring Boot JAR의 애플리케이션 바이트코드에서 선언된 메서드 호출 관계를 추출하고, Call Graph와 BFS를 이용하여 호출 경로를 분석합니다.

```text
Spring Boot JAR
    → javap 기반 바이트코드 분석
    → 메서드 호출 관계 추출
    → Call Graph 구성
    → BFS 경로 탐색
    → REACHABLE / UNKNOWN
```

메서드 이름과 JVM Descriptor를 함께 사용하여 오버로딩된 메서드를 구분합니다.

| 분석 지표 | 결과 |
| --- | ---: |
| Classes | 35 |
| Methods | 344 |
| Call Edges | 815 |
| 미해석 invokedynamic | 30 |

![Reachability Metrics](security-platform/docs/images/reachability-metrics.png)

![Reachability Path](security-platform/docs/images/reachability-path.png)

분석 결과와 JAR SHA-256, 호출 관계 및 바이트코드 위치 정보를 JSON 증적으로 저장합니다.

현재 구현은 선언된 호출 관계를 분석하는 MVP입니다. 동적 디스패치, Reflection, 프레임워크 연결 및 의존 라이브러리 내부 호출은 분석 범위에 포함되지 않습니다.

경로가 발견되지 않은 경우 UNKNOWN으로 표시하며, 호출 경로가 존재하더라도 실제 악용 가능성을 확정하지 않습니다.

## 6. 기술 스택

| 영역 | 기술 |
| --- | --- |
| Backend | Java 17, Spring Boot, Gradle |
| Frontend | React, TypeScript, Vite |
| SAST | Semgrep, CodeQL, SpotBugs, FindSecBugs |
| SBOM / SCA | Syft, Grype |
| Reachability | javap, Call Graph, BFS |
| Evidence | JSON, SARIF, XML, SHA-256 |

## 7. 프로젝트 구조

```text
sec-assess/
├── src/                    # Calendar 분석 대상
├── gradle/wrapper/
├── gradlew.bat
├── build.gradle
└── security-platform/
    ├── backend/
    │   └── src/main/java/com/security/platform/
    │       ├── dashboard/   # 대시보드 API
    │       ├── scan/        # 분석 도구 실행
    │       ├── finding/     # 결과 파싱 및 그룹화
    │       └── research/    # Call Graph 및 BFS
    ├── frontend/           # React 대시보드
    ├── docs/               # 실행 증적 및 개발 기록
    └── workspace/          # 로컬 분석 결과
```

주요 기능 중심의 구조이며 이전 개발 단계의 실험 자료가 별도로 남아 있을 수 있습니다.

| 핵심 구현 | 주요 소스코드 |
| --- | --- |
| 공통 실행 엔진 | ProcessRunner.java, SecurityScanner.java |
| 분석 상태 관리 | ScanService.java, LocalScanners.java |
| 분석 결과 파싱 | ReportParser.java |
| 후보 그룹화 | FindingGrouper.java |
| 바이트코드 분석 | JarCallGraph.java |
| 호출 경로 탐색 | CallGraph.java |

## 8. 실행 방법

### Requirements

- JDK 17
- Node.js (Vite 7 지원 버전), npm
- Semgrep, Syft, Grype
- CodeQL CLI 및 Java query pack (선택)

### Backend

저장소 최상위 경로에서 실행합니다.

```powershell
.\gradlew.bat -p security-platform\backend clean test
.\gradlew.bat -p security-platform\backend bootRun
```

### Frontend

별도의 터미널에서 실행합니다.

```powershell
cd security-platform\frontend
npm install
npm run build
npm run dev
```

브라우저에서 http://127.0.0.1:5173 에 접속합니다.

분석 도구의 설치 경로 및 환경 설정이 필요할 수 있습니다. CodeQL은 사용권한이 허용되는 환경에서만 활성화합니다.

## 9. 향후 연구 방향

- 의존 라이브러리 내부 호출 관계 분석
- CVE-to-method 자동 매핑
- Data Flow 및 Taint Analysis
- Exploitability 기반 취약점 우선순위 판단
- 증거 기반 VEX 생성
- CI/CD 연계 및 다양한 분석 대상 지원

위 항목은 향후 연구 및 확장 계획이며 현재 구현된 기능은 아닙니다.

## 10. 프로젝트 범위 및 개발 기여

실무에서 경험한 문제를 바탕으로 요구사항 정의, 기능 설계 검토, AI 보조 구현, 설정 및 오류 수정, 실행 검증과 결과 정리를 수행했습니다.

현재 프로젝트는 로컬 연구용 프로토타입이며 운영 환경에 적용된 제품은 아닙니다.

기존 실행 화면은 개발 당시의 검증 기록으로, 현재 메뉴 구성과 일부 차이가 있을 수 있습니다.

본인 소유 또는 명시적으로 허가된 대상에만 분석을 수행하며, 실습용 애플리케이션을 외부 네트워크에 노출하지 않습니다.