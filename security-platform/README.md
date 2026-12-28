# Security Assessment Platform 2.0

Java 기반 애플리케이션을 대상으로 하는 로컬 통합 보안 분석 플랫폼입니다.

## Core Features

- SAST: Semgrep, CodeQL, SpotBugs / FindSecBugs
- SBOM: Syft
- SCA: Grype
- Finding normalization and candidate grouping
- Java Bytecode Reachability: javap, Call Graph, BFS

## Architecture

- backend: Spring Boot REST API 및 분석 엔진
- frontend: React / TypeScript 대시보드
- workspace: 로컬 분석 결과 및 증적

## Documentation

프로젝트 개요, 실행 방법, 검증 결과 및 분석 한계는
[메인 README](../README.md)를 참고해 주세요.

이전 개발 단계의 실험 자료와 문서는 현재 포트폴리오 기능 범위와 구분합니다.

## Scope

AI 보조 개발을 활용한 로컬 연구용 프로토타입입니다.

Reachability 결과는 실제 취약점 악용 가능성을 확정하지 않습니다.
CVE 자동 매핑, Exploitability 분석 및 VEX 생성은 향후 연구 범위입니다.