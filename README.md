# 김김김전전이

<div align="center">
  <p><b>브랜드 입점형 의류 커머스 플랫폼 백엔드</b></p>
  <img src="https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white" />
  <img src="https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white" />
  <img src="https://img.shields.io/badge/Redis-7.4-DC382D?logo=redis&logoColor=white" />
  <img src="https://img.shields.io/badge/AWS-232F3E?logo=amazonwebservices&logoColor=white" />
  <img src="https://img.shields.io/badge/GitHub_Actions-2088FF?logo=githubactions&logoColor=white" />
  <br/><br/>
  <a href="https://kkkjji.click"><code>🛍️ 서비스 바로가기</code></a>
  <a href="https://github.com/kimkimkimjeonjeoni/kimkimkimjeonjeoni/wiki"><code>📚 위키</code></a>
</div>

<br/>

- 무신사, 쿠팡처럼 여러 브랜드가 입점해, 고객이 한곳에서 편하게 쇼핑할 수 있는 의류 커머스 사이트를 만드는 프로젝트
- 고객, 셀러(입점 브랜드), 플랫폼 관리자 세 역할의 백엔드 API에 집중
- 기능 구현에 그치지 않고 동시성 제어, 캐싱, 인덱스 최적화, 실시간 채팅을 직접 적용하고 검증하는 것을 목표로 개발
- **개발 기간**: 2026.12.18 ~ 2027.01.04

## 목차

- [1. 주요 기능](#1-주요-기능)
- [2. 아키텍처 & 적용 기술](#2-아키텍처--적용-기술)
- [3. ERD & API 명세](#3-erd--api-명세)
- [4. 트러블 슈팅 & 성능 개선](#4-트러블-슈팅--성능-개선)
- [5. 기술적 의사 결정](#5-기술적-의사-결정)
- [6. 역할 분담 & 협업 방식](#6-역할-분담--협업-방식)

<br/>

## 1. 주요 기능

자세한 사항은 👉 [위키](https://github.com/kimkimkimjeonjeoni/kimkimkimjeonjeoni/wiki/주요-기능)  <!-- 위키 페이지 이름 정해지면 링크 수정 -->

| 역할 | 기능 |
|---|---|
| 고객 | 회원가입, 로그인, 프로필 사진(S3 Presigned URL), 배송지, 회원 등급<br>상품 조회, 검색, 좋아요, 인기 검색어, 인기 카테고리<br>장바구니(셀러 쿠폰, 타임세일 가격 반영), 주문, 결제(PortOne), 구매 확정<br>취소, 반품, 교환 클레임, 환불<br>선착순 쿠폰, 브랜드 쿠폰 받기, 내 쿠폰함, 타임세일<br>리뷰, 브랜드, 실시간 상담 |
| 셀러 | 가입, 입점 신청, 로그인, 내 정보, 비밀번호 찾기<br>브랜드, 상품 등록, 주문, 클레임 처리<br>셀러 쿠폰 발급, 매출 조회 |
| 플랫폼 관리자 | 셀러 입점 승인, 정지, 상품 승인과 반려, 카테고리, 회원 관리<br>플랫폼 쿠폰, 선착순 이벤트, 타임세일 운영<br>관리자 활동 로그(AOP), 상담 배정, 종료 |

<br/>

## 2. 아키텍처 & 적용 기술

### 아키텍처

자세한 사항은 👉 [위키](https://github.com/kimkimkimjeonjeoni/kimkimkimjeonjeoni/wiki/Architecture)  <!-- 위키 페이지 이름 정해지면 링크 수정 -->

<!-- 아키텍처 그림 -->

- `main`에 머지되면 GitHub Actions가 이미지를 빌드해 Amazon ECR에 올리고, Auto Scaling Group 인스턴스 새로고침으로 배포합니다. 실패하면 이전 이미지로 되돌립니다.
- 설정값은 AWS Parameter Store, 이미지 파일은 S3에 둡니다.

### 적용 기술

| 구분 | 기술 |
|---|---|
| Backend | Java 17, Spring Boot 4.2, Spring Data JPA, QueryDSL, Spring Security, JWT, WebSocket(STOMP), Spring AOP |
| Database | MySQL 8.4, Flyway |
| Cache / Messaging | Redis 7.4 (캐시, Pub/Sub), Caffeine |
| External | PortOne, AWS S3, AWS Parameter Store |
| Infra | Docker, GitHub Actions, Amazon ECR, EC2 Auto Scaling |
| Frontend | React, Vite |
| Code Quality | Spotless(네이버 포매터), Checkstyle(네이버 규칙), CodeRabbit |

<br/>

## 3. ERD & API 명세

자세한 사항은 👉 [위키](https://github.com/kimkimkimjeonjeoni/kimkimkimjeonjeoni/wiki/ERD-API)  <!-- 위키 페이지 이름 정해지면 링크 수정 -->

<br/>

## 4. 트러블 슈팅 & 성능 개선

자세한 사항은 👉 [위키](https://github.com/kimkimkimjeonjeoni/kimkimkimjeonjeoni/wiki/Troubleshooting)  <!-- 위키 페이지 이름 정해지면 링크 수정 -->

- 🎯 선착순 쿠폰 초과 발급과 데드락
- <!-- 김다현 -->
- <!-- 김다은 -->
- <!-- 전주한 -->
- <!-- 이정현 -->
- <!-- 김명현 -->

<br/>

## 5. 기술적 의사 결정

자세한 사항은 👉 [위키](https://github.com/kimkimkimjeonjeoni/kimkimkimjeonjeoni/wiki/Decision)  <!-- 위키 페이지 이름 정해지면 링크 수정 -->

- 💡 선착순 쿠폰 동시성 제어에 비관적 락을 선택한 이유
- <!-- 팀원 -->

<br/>

## 6. 역할 분담 & 협업 방식

| 이름 | 담당 |
|---|---|
| [김명현](https://github.com/myhyeoeo) (팀장) | 브랜드, 리뷰(조회 인덱스), 장바구니, 셀러 쿠폰 적용, Flyway 도입 |
| [김다은](https://github.com/euneuneun) | 공통 모듈, 로그인, 토큰, 회원, 관리자, 회원 등급, 프로필 사진(S3), 프론트엔드, Docker, CI/CD |
| [김다현](https://github.com/ITLulu-ux) | 카테고리, 상품, 관리자 상품 승인과 반려, 좋아요, 검색 v1/v2와 캐시, 인기 검색어, 인기 카테고리, 재고 차감, 셀러 클레임 처리 |
| [이정현](https://github.com/GreenAbocado) | 실시간 상담(STOMP 인증, 메시지, ACK, 배정, 종료, 목록), Redis Pub/Sub |
| [전영주](https://github.com/youngju0zoo) | 쿠폰, 선착순 발급, 타임세일 한정 수량, 동시성 제어, 셀러(가입, 승인, 정지, 내 정보, 매출), 관리자 로그, README와 위키 작성 |
| [전주한](https://github.com/gproject25) | 주문, 셀러 주문 관리, 결제, PortOne 웹훅, 주문서 쿠폰, 클레임, 환불 |

**협업 규칙**

- 이슈 → 브랜치(`feature/이슈번호-이니셜-요약`) → PR → `develop`
- PR은 400줄 이하, 2명 이상 승인 후 머지
- PR마다 CI(Spotless, Checkstyle, 테스트)와 CodeRabbit 리뷰
- 매일 10:00 할 일 공유 / 14:30 중간 공유 / 19:30 정리
