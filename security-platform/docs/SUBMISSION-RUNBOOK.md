# Security Assessment Platform 실행 가이드

## 1. 실행 환경

- Windows / PowerShell
- JDK 17
- Node.js 및 npm
- Semgrep, Syft, Grype
- CodeQL CLI (선택)
- Gradle Wrapper

기존 workspace는 삭제하지 않습니다.

## 2. Backend 실행

저장소 최상위 경로에서 실행합니다.

    .\gradlew.bat -p security-platform\backend bootRun

분석 도구 설치 경로 및 환경변수 설정이 필요할 수 있습니다.
CodeQL은 사용권한이 허용되는 환경에서만 활성화합니다.

## 3. Frontend 실행

별도 터미널에서 실행합니다.

    cd security-platform\frontend
    npm install
    npm run dev

접속 주소: http://127.0.0.1:5173

## 4. 기능 검증

- Overview: 전체 대시보드 확인
- Security Scan: 분석 도구 실행 및 결과 확인
- Findings: 분석 결과 통합 및 후보 그룹 확인
- SBOM & CVE: 컴포넌트 및 의존성 취약점 확인
- Reachability: Call Graph 생성 및 호출 경로 분석

## 5. 분석 결과 저장 위치

- security-platform/workspace/
- 도구별 원본 분석 결과 및 실행 로그
- Reachability 분석 결과 JSON

## 6. 분석 범위

현재 분석 대상은 Calendar 애플리케이션입니다.

Reachability는 선언된 메서드 호출 관계를 분석하며 실제 악용 가능성을 확정하지 않습니다.

본 프로젝트는 로컬 연구용 프로토타입이며 외부 네트워크에 노출하지 않습니다.