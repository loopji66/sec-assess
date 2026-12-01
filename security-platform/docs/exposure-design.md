# CVE Exposure Analysis — P07/P10 설계 초안 (미구현)

CVE 별 공식 권고 URL, 발행일, 조회일, 대상 제품/버전, 출처별 근거를 보존한다. 침해사고 관측과 CVE 존재, 실습 재현을 서로 다른 증거로 취급한다. Java4Shell 식별자 및 결과는 별도 분석 자료 검증 전까지 등록하지 않는다.

향후 모델: Advisory, IncidentReference, ComponentObservation, EnvironmentObservation (OS/CPU/JVM), ReachabilityAssessment, ExploitabilityAssessment, LabVerification, PatchComparison. 각 평가에 대상/버전/범위/시각/방법/근거 ID/한계를 연결한다. 원본 파일 해시와 도구/규칙 버전, 코드 커밋을 기록한다. 공통 Finding과 Evidence는 P03에서 정의하고 연계한다. 원본 요청/응답은 민감정보 제거 후 보존한다.

평가 상태 예시: UNKNOWN, NOT_TESTED, CONDITION_MET, CONDITION_NOT_MET (조건 평가); REACHABLE, UNREACHABLE_IN_ANALYZED_SCOPE, UNKNOWN (호출 경로); REPRODUCED, NOT_REPRODUCED, INCONCLUSIVE, NOT_TESTED (격리 검증). 재현 실패는 안전 판정이 아니다. 근거 부족 시 VEX not_affected를 자동으로 생성하지 않는다.

격리 실습은 플랫폼에서 자동 공격 실행하지 않는다. 별도 허가된 테스트베드에서 검증한 결과만 가져오는 방식부터 구현한다. 현재 디렉터리는 확장 지점 문서이며 실제 분석 엔진이나 CVE DB는 없다.
