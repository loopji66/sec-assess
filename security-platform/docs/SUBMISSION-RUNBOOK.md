# 최종 지원용 실행 가이드 (Windows PowerShell)

## 0. 실행 준비
- JDK 17, Node.js, npm 및 필요한 보안 분석 도구 설치
- GitHub 저장소를 복제한 후 저장소 루트에서 실행
- 본 가이드의 예시 경로는 C:\dev\sec-assess
- 기존 Calendar build.gradle의 FindSecBugs 1.14.0 설정 유지
- 기존 분석 이력이 있는 경우 workspace 삭제 금지
- 공개 저장소에는 실제 인증정보, DB 덤프, 분석 원본, 외부 분석 도구 바이너리 및 로컬 workspace를 포함하지 않음
- 교육·연구 목적의 로컬 실행 환경이며 운영 배포 및 외부 네트워크 노출 금지

## 1. Terminal 1 (합성 정책 서버)
```powershell
cd C:\dev\sec-assess
java .\security-platform\labs\local-policy\LocalPolicyLab.java vulnerable
```

## 2. Terminal 2 (Backend)
```powershell
cd C:\dev\sec-assess
$env:SEMGREP_EXE = (Get-Command semgrep.exe -CommandType Application -ErrorAction Stop).Source
$env:SYFT_EXE = (Get-Command syft.exe -CommandType Application -ErrorAction Stop).Source
$env:GRYPE_EXE = (Get-Command grype.exe -CommandType Application -ErrorAction Stop).Source
$env:CODEQL_EXE = 'C:\tools\codeql\codeql.exe'
$env:ASSESSMENT_VERIFICATION_ENABLED = 'true'
$env:LAB_A_PASSWORD = 'fixture-a-only'
$env:LAB_B_PASSWORD = 'fixture-b-only'
$env:LAB_ADMIN_PASSWORD = 'fixture-admin-only'
# CodeQL 사용이 허용된 경우에만 다음 주석 해제
# $env:ASSESSMENT_CODEQL_ENABLED = 'true'
.\gradlew.bat -p security-platform\backend clean test
```
테스트가 성공한 경우에만 같은 Terminal에서 ` .\gradlew.bat -p security-platform\backend bootRun`.

## 3. Terminal 3 (Frontend)
```powershell
cd C:\dev\sec-assess\security-platform\frontend
npm install
npm run build
npm run dev
```
http://127.0.0.1:5173 접속. 8080 backend, 8091 lab, 5173 UI. 새 ZIP 적용 후 기존 이력은 그대로 남아 있음.

## 4. 실제 실행 검증 (시간 우선순위)
1. Findings / SBOM & CVE에서 이전 정상 Syft 이력 선택. 기존 4개 도구 성공 화면과 JSON 증적 확보. SpotBugs 수정 검증을 위해 시간 여유가 있으면 새 Security Scan 1회. 이전 이력은 재분류하지 않음. CodeQL 미활성화이면 전체 실행은 PARTIAL일 수 있음.
2. Reachability: 기존 Syft 성공 이력 선택 → Call Graph 생성. Entry 검색 `AdminController#fileCheck(Ljava/lang/String;)` 선택. Sink 검색 `java.lang.Runtime#exec(Ljava/lang/String;)` 선택. BFS 분석 → 실제 경로가 나오면 화면 캡처 및 JSON 다운로드. `AdminController → AdminService → Runtime.exec`는 원본 소스에서 예상되는 경로이며 사용자 JAR에서 검증해야 함. 경로는 취약성 또는 공격자 입력을 증명하지 않음. 전체 라이브러리 CVE 도달성 분석은 아님.
3. Dynamic Verification: `baseline` 레이블로 실행. 정책 위반 FAIL은 정상 검출, 프로그램 오류와 구분. Terminal 1 Ctrl+C 후 `java .\security-platform\labs\local-policy\LocalPolicyLab.java fixed` 재실행. `patched` 레이블로 동일 테스트. Remediation에서 before/after 비교. Reports에서 Markdown 다운로드. 정적 분석의 대상은 Calendar이고 동적 검증 대상은 합성 서버라 하나의 대상 보고서로 섞지 않음.
4. 별도의 Terminal 4에서 다음 실행 (Backend/Frontend 그대로 유지):
```powershell
cd C:\dev\sec-assess
.\gradlew.bat -p security-platform\labs\fuzzing fuzzCompare --console=plain
```
Jazzer 0.30.0 의존성 다운로드 필요. JDK 17, Windows x64 필요. 두 모드 각각 15초 fuzz budget (빌드/다운로드/JVM 준비 제외). 기존 서버와 별도 프로세스. Jazzer Fuzzing 메뉴 → 결과 새로고침. baseline POLICY_VIOLATION, fixed NO_VIOLATION_OBSERVED를 기대하되 실제 실행값 확인. 결과가 INCONCLUSIVE거나 기록 없음이면 실패 로그 또는 의존성 오류 점검, 미검증으로 제출. 알려진 seed를 제공한 실험이므로 신규 취약점 발견이라고 주장하지 않음.

## 5. 증적 위치
- 기존 스캔: `security-platform/workspace/<scan UUID>/manifest.json`, 도구별 원본 결과 및 로그.
- Reachability: `workspace/research/reachability/<UUID>.json` (JAR SHA-256, method descriptor, opcode, offset, BFS 경로).
- Jazzer: `workspace/research/fuzzing/<UUID>/run.json`, stdout.log, stderr.log, corpus/, artifacts/.
- P04~P06: `workspace/verification/`, 내려받은 Markdown 보고서.
- PPT: (1) 도구 실행 결과 (2) Findings (3) Reachability 경로 (4) P04~P05 비교 (5) Jazzer 결과 (6) 보고서. 민감정보, 사용자 경로, 토큰을 가리고 게시.

## 6. 시간이 부족하면
기존 스캔 결과를 활용해 Reachability부터 확인. 20분 이내 Jazzer가 실행되지 않으면 구현/미검증으로 명시하고 제출 자료 작성. 전체 P06 보고서가 생성되지 않으면 별도 증적을 사용. 새 CVE 심층 분석, VEX, AI, 전체 데이터 흐름 구현은 지원 이후.

Optional if Jazzer cannot start: ` .\gradlew.bat -p security-platform\labs\fuzzing policySmoke` checks the known input without Jazzer. It is a seed-only regression test, not a coverage-guided fuzzing result, and does not populate the Jazzer screen.
