# 모두잇 Server

지금 기분과 원하는 강도에 맞춰 자기계발 루틴을 추천하고, 하루를 마치면 달성률과 피드백을 남기는 앱 **모두잇**의 백엔드 서버입니다.

용인대학교 동아리 AI Service Lab의 **팀 프로젝트**입니다. 이 저장소는 팀의 서버 코드를 배포하면서 사용한 저장소이고, 앱 화면은 [앱 저장소](https://github.com/YonginUniv-AI-Service-LAB/YIU-AISL-ModoIt-APP)에 있습니다.

## 화면

| 사전 조사 | 나의 루틴 | 하루 피드백 | 피드백 달력 |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/survey.png" width="200" alt="요즘 감정을 고르는 화면"> | <img src="docs/images/main.png" width="200" alt="오늘의 루틴 목록과 완료 표시"> | <img src="docs/images/feedback.png" width="200" alt="오늘의 달성률과 감정 입력"> | <img src="docs/images/calendar.png" width="200" alt="날짜별 달성률 달력"> |

이 서버와 앱을 로컬에서 함께 실행하고 예시 데이터를 넣어 웹 브라우저에서 캡처했습니다. 앱 화면은 프론트엔드 팀원들이 만들었습니다.

## 구조

```mermaid
flowchart TB
    U[사용자] --> F["앱 (React Native, Expo)"]
    F -->|"REST API, 세션 쿠키"| S
    subgraph CT["Cloudtype"]
        S["백엔드 서버 (이 저장소)<br/>Spring Boot, Docker"]
        S -->|"JPA"| D[("MariaDB")]
    end
    S -->|"인증번호"| M["Gmail SMTP"]
    J["추천 루틴 540개 (JSON)"] -->|"첫 실행 때 저장"| S
```

## 원우민이 맡은 부분

- **배포**: Dockerfile에서 빌드와 실행 단계를 나누고, `cloudtype.yml`로 서버와 MariaDB를 Cloudtype에 배포했습니다. DB 접속 정보는 환경 변수로 받습니다.
- **추천 루틴 초기화**: 서버가 시작될 때 추천 루틴 테이블이 비어 있으면 JSON 파일의 루틴 540개를 저장합니다. 이미 있으면 건너뜁니다.
- **이메일 인증 설정**: 배포 환경에서 인증번호 메일을 보낼 수 있게 Gmail SMTP를 설정했습니다.
- **시간대**: DB와 JSON 응답의 시간을 한국 시간으로 맞췄습니다.
- **비밀번호 재설정 보완**: 인증번호 없이도 비밀번호를 바꿀 수 있던 문제를 고쳤습니다. 서버가 인증번호를 직접 확인하고, 5분이 지났거나 5번 틀렸거나 이미 사용한 번호는 거절합니다.

## 기술

| 분야 | 사용 기술 |
| --- | --- |
| 언어, 프레임워크 | Java 17, Spring Boot 3.4 |
| 데이터 | Spring Data JPA, MariaDB |
| 인증 | Spring Security, 세션, BCrypt |
| 배포 | Docker, Cloudtype |
| 빌드 | Gradle |

## API

| 경로 | 메서드 | 기능 |
| --- | --- | --- |
| `/email-auth`, `/email-check` | POST | 인증번호 발송, 확인 |
| `/join`, `/login`, `/logout` | POST | 가입, 로그인, 로그아웃 |
| `/password-reset` | POST | 비밀번호 재설정 |
| `/pre-research` | POST | 감정과 원하는 강도 저장 |
| `/recommendation` | GET | 감정, 강도, 분야에 맞는 루틴 추천 |
| `/start` | POST | 추천받은 루틴으로 시작 |
| `/main` | GET | 날짜별 루틴 조회 |
| `/check-routine` | POST | 루틴 완료 표시와 취소 |
| `/add-routine` | POST | 루틴 직접 추가 |
| `/edit-routine-detail/{id}` | GET | 루틴 상세 조회 |
| `/edit-routine-detail` | PATCH | 루틴 수정 |
| `/finish` | POST | 하루 루틴 마치기 |
| `/feedback-card` | GET, POST | 달성률 조회, 감정과 강도 피드백 저장 |
| `/recommend-routine` | GET, POST | 피드백에 맞는 루틴 추천, 저장 |
| `/edit-routine` | GET, POST | 삭제할 루틴 조회, 삭제 |
| `/check-feedback-card` | GET | 월별 피드백 조회 |
| `/sample-routine/emotion`, `/sample-routine/difficulty` | GET | 감정별, 강도별 루틴 보기 |
| `/sample-routine` | POST | 고른 루틴 저장 |

## 실행

JDK 17과 MariaDB가 필요합니다. 아래 환경 변수를 넣고 `prod` 프로필로 실행합니다.

| 환경 변수 | 내용 |
| --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:mariadb://localhost:3306/데이터베이스이름` |
| `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | DB 계정 |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | 인증 메일을 보낼 Gmail 주소와 앱 비밀번호 |
| `PORT` | 서버 포트 (기본값 8080) |

```bash
SPRING_PROFILES_ACTIVE=prod ./gradlew bootRun
```
