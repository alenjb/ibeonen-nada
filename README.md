# 이번엔 나다

로또 6/45 번호를 뽑고, 당첨 결과를 알림으로 받는 웹 서비스입니다.
초대받은 사람만 쓰는 비공개 서비스이며, 모바일과 PC를 모두 지원합니다.

> 현재 2단계(당첨 확인과 알림)까지 개발했습니다.

## 기능

- [x] 초대 코드 가입과 로그인
- [x] 로또 번호 1~10게임 자동 생성
- [x] 산 번호 등록과 당첨 내역
- [x] 당첨 확인과 토요일 21:05 알림 (웹 푸시, 이메일)
- [ ] 동행복권 구매 연동 (약관 확인 후 진행)

## 기술 스택

Java 21, Spring Boot, Spring Security, Thymeleaf, PostgreSQL, Gradle, Docker

## 실행 방법

Java 21과 Docker가 필요합니다.

1. `cp .env.example .env`로 복사하고 값을 채웁니다.
   - `INVITE_CODE`: 비어 있으면 아무도 가입할 수 없습니다.
   - `DB_USERNAME`, `DB_PASSWORD`: 로컬에서는 [`compose.yaml`](compose.yaml)의 값을 씁니다.
   - `CREDENTIAL_KEY`: 비어 있으면 동행복권 비밀번호 저장만 쓸 수 없습니다. 바꾸면 이미 저장된 비밀번호를 풀 수 없습니다.
   - `MAIL_*`: SMTP 서버 정보입니다. STARTTLS를 지원해야 하며, 비어 있으면 이메일 알림만 쓸 수 없습니다.
   - `VAPID_*`: `npx web-push generate-vapid-keys`로 만든 키와 연락 주소입니다. 비어 있으면 웹 푸시만 쓸 수 없습니다. 바꾸면 기기마다 알림을 다시 켜야 합니다.
2. DB와 서버를 실행합니다.

   ```sh
   docker compose up -d
   set -a; source .env; set +a
   ./gradlew bootRun
   ```

3. http://localhost:8080/signup 에서 가입합니다.

웹 푸시는 HTTPS 또는 localhost에서만 켤 수 있습니다. 결과는 토요일 21:05부터 5분마다, 일요일 09:05에 한 번 더 확인하므로 그때 서버가 켜져 있어야 합니다.

테스트는 `./gradlew test`로 실행하며, DB를 따로 띄우지 않아도 됩니다.

## 문서

- [기획서](docs/PLAN.md)
- [커밋 규칙](CONTRIBUTING.md)
- [화면 시안 원본](docs/design)

## 주의

- 동행복권의 공식 서비스가 아닙니다.
- 인터넷 구매 한도는 1인당 회차별 5,000원이며, 19세 미만은 구매할 수 없습니다.
- 실제 비밀번호, 암호화 키, 초대 코드는 커밋하지 않습니다.
