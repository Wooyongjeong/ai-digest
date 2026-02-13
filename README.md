# AI Digest

사용자가 구독한 주식 종목의 뉴스/시황을 매일 아침 메일로 전달하는 **Stock Newsletter SaaS**입니다.

- **Language**: Java 21
- **Framework**: Spring Boot 3.5.10
- **Core Stack**: Spring Security, Redis(Session), MySQL(JPA), Kafka, Scheduler, Mail

---

## 1. 목표

사용자는 이메일/비밀번호로 가입하고 로그인한 뒤, 원하는 종목(복수 가능)을 구독합니다.
매일 아침 스케줄러가 종목별 뉴스레터 생성을 요청하고(외부 Dummy API), 생성 결과를 구독자 이메일로 발송합니다.

마지막 2개 흐름(뉴스레터 생성 요청, 메일 발송)은 Kafka 기반 비동기 이벤트로 처리합니다.

---

## 2. 핵심 기능

1. 이메일 + 비밀번호 회원가입/로그인
2. Redis 기반 세션 관리
3. 종목 구독 관리(1명의 사용자 -> N개 종목)
4. 매일 아침 스케줄러로 종목별 뉴스레터 생성 요청
5. Dummy 외부 API로 뉴스/시황 기반 뉴스레터 생성
6. 생성된 뉴스레터를 해당 종목 구독자들에게 이메일 발송
7. Kafka를 이용한 비동기 파이프라인

---

## 3. 아키텍처

```mermaid
flowchart LR
    U[User] -->|HTTP| API[Spring Boot API]
    API --> DB[(MySQL)]
    API --> R[(Redis Session)]

    SCH[Scheduler] -->|Publish| K1[(Kafka: newsletter.generate.request)]
    K1 --> GEN[Newsletter Generator Consumer]
    GEN --> DUMMY[Dummy External API]
    GEN -->|Publish| K2[(Kafka: newsletter.generated)]
    K2 --> MAIL[Mail Sender Consumer]
    MAIL --> SMTP[SMTP Server]
```

### 처리 원칙

- API 서버는 인증/구독/관리 책임
- 스케줄러는 이벤트만 발행(작업 트리거)
- 생성/발송은 Consumer에서 분리 처리
- 실패는 재시도 + DLQ 전략으로 복구 가능하게 설계

---

## 4. 도메인 모델

### `users`

- `id` (PK)
- `email` (Unique)
- `password_hash`
- `created_at`, `updated_at`

### `stocks`

- `id` (PK)
- `symbol` (Unique, 예: AAPL, TSLA)
- `name`
- `market` (NASDAQ, NYSE 등)

### `subscriptions`

- `id` (PK)
- `user_id` (FK -> users)
- `stock_id` (FK -> stocks)
- `created_at`
- Unique(`user_id`, `stock_id`)

### `newsletters`

- `id` (PK)
- `stock_id` (FK -> stocks)
- `target_date` (발송 기준일)
- `subject`
- `content` (HTML/Text)
- `source_payload` (Dummy API 응답 원본 JSON, Optional)
- `status` (GENERATED, SENT, FAILED)
- `created_at`, `updated_at`

---

## 5. Kafka 이벤트 설계

### Topic

- `newsletter.generate.request`
- `newsletter.generated`
- `newsletter.dead-letter` (선택)

### Event: `newsletter.generate.request`

```json
{
  "eventId": "uuid",
  "occurredAt": "2026-02-13T06:00:00Z",
  "stockSymbol": "AAPL",
  "targetDate": "2026-02-13"
}
```

### Event: `newsletter.generated`

```json
{
  "eventId": "uuid",
  "occurredAt": "2026-02-13T06:00:10Z",
  "stockSymbol": "AAPL",
  "targetDate": "2026-02-13",
  "subject": "[AAPL] Morning Digest - 2026-02-13",
  "content": "<html>...</html>"
}
```

---

## 6. 스케줄링 정책

- 기본 발송 생성 시각: **매일 오전 6시 (Asia/Seoul)**
- Cron 예시:
  - `0 0 6 * * *`

동작 순서:

1. 구독 중인 종목 목록 조회(중복 제거)
2. 종목별 `newsletter.generate.request` 발행
3. 생성 Consumer가 Dummy API 호출 후 뉴스레터 생성
4. `newsletter.generated` 발행
5. 메일 Consumer가 구독자 목록 조회 후 일괄 발송

---

## 7. 인증/세션

- Spring Security + Form/Login API
- 로그인 성공 시 Redis에 세션 저장
- 세션 기반 인증 상태 유지
- 비밀번호는 BCrypt 해시 저장

권장 보안 설정:

- `HttpOnly`, `Secure` 쿠키
- CSRF 정책(API 스타일에 맞게 설정)
- 로그인 시도 제한(추후)

---

## 8. API 초안

### Auth

- `POST /api/v1/auth/signup`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/logout`
- `GET /api/v1/auth/me`

### Subscription

- `GET /api/v1/subscriptions`
- `POST /api/v1/subscriptions` (종목 구독)
- `DELETE /api/v1/subscriptions/{symbol}` (구독 해지)

### Stock (선택)

- `GET /api/v1/stocks/search?keyword=...`
- `POST /api/v1/stocks` (관리용 seed)

### Admin/Batch (선택)

- `POST /api/v1/admin/newsletters/trigger?date=2026-02-13`

---

## 9. 설정 (`application.yml` 권장)

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ai_digest
    username: ai_digest
    password: ai_digest
  jpa:
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        format_sql: true
  data:
    redis:
      host: localhost
      port: 6379
  session:
    store-type: redis
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: ai-digest
      auto-offset-reset: earliest
  mail:
    host: localhost
    port: 1025
    username:
    password:

app:
  scheduler:
    timezone: Asia/Seoul
    morning-cron: "0 0 6 * * *"
  newsletter:
    dummy-api-base-url: http://localhost:8089
```

---

## 10. 로컬 실행

### 1) 인프라 실행 (Docker Compose)

```bash
docker compose up -d
```

실행 서비스:

- MySQL: `localhost:3306`
- Redis: `localhost:6379`
- Kafka: `localhost:9092`
- Kafka UI: `http://localhost:8085`
- MailHog SMTP: `localhost:1025`
- MailHog UI: `http://localhost:8025`
- Dummy API (WireMock): `http://localhost:8089`

중지:

```bash
docker compose down
```

볼륨까지 삭제:

```bash
docker compose down -v
```

### 2) Dummy API 동작 확인 (선택)

```bash
curl -s -X POST http://localhost:8089/api/v1/newsletters/generate \
  -H 'Content-Type: application/json' \
  -d '{"stockSymbol":"AAPL","targetDate":"2026-02-13"}'
```

### 3) 애플리케이션 실행

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

### 4) 테스트 실행

```bash
./gradlew test
```

커버리지 리포트 생성(HTML):

```bash
./gradlew jacocoTestReport
```

리포트 경로:

- `build/reports/jacoco/test/html/index.html`

커버리지 게이트 검사(기준 미달 시 실패):

```bash
./gradlew check
```

- Line Coverage 최소: `75%`
- Branch Coverage 최소: `70%`

### 5) 주요 API 빠른 확인

회원가입:

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"user1@example.com","password":"password1234"}'
```

로그인(세션 쿠키 저장):

```bash
curl -i -c cookie.txt -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"user1@example.com","password":"password1234"}'
```

종목 구독:

```bash
curl -i -b cookie.txt -X POST http://localhost:8080/api/v1/subscriptions \
  -H 'Content-Type: application/json' \
  -d '{"symbol":"AAPL","name":"Apple Inc.","market":"NASDAQ"}'
```

수동 뉴스레터 생성 트리거:

```bash
curl -i -b cookie.txt -X POST \"http://localhost:8080/api/v1/admin/newsletters/trigger?date=2026-02-13\"
```

메일 확인:

- MailHog UI: `http://localhost:8025`

### 6) API 문서 확인 (Swagger)

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

선택 이유:

- 현재 단계에서는 API를 빠르게 확인/실행(try-out)하고 프론트/백엔드 협업 속도를 높이는 것이 중요하므로
  문서 자동화 + 실시간 실행이 가능한 Swagger(Springdoc)를 기본 도구로 채택

---

## 11. 패키지 구조 예시

```text
com.github.wooyong.aidigest
├─ auth
├─ user
├─ stock
├─ subscription
├─ newsletter
│  ├─ scheduler
│  ├─ producer
│  ├─ consumer
│  └─ external
├─ mail
├─ common
└─ config
```

---

## 12. 구현 로드맵

1. 회원가입/로그인 + Redis 세션
2. 종목/구독 CRUD
3. 스케줄러 + Kafka Producer
4. Dummy API 연동 Consumer (뉴스레터 생성)
5. 메일 발송 Consumer
6. 재시도/DLQ/모니터링
7. 통합 테스트 및 운영 설정 고도화

---

## 13. 테스트 전략

- 단위 테스트: 도메인/서비스 로직
- 슬라이스 테스트: WebMvc, DataJpa
- 통합 테스트: Testcontainers(MySQL/Redis/Kafka)
- E2E 시나리오:
  1. 사용자 가입/로그인
  2. 종목 2개 구독
  3. 스케줄 트리거
  4. 뉴스레터 생성 이벤트 확인
  5. MailHog 수신 검증

---

## 14. 향후 확장

- AI 요약 품질 개선(LLM Prompt/Template 버전관리)
- 사용자별 발송 시간대 설정
- 중복 메일 방지(Idempotency Key)
- 발송 결과 추적(Open/Click)
- 멀티 테넌시/과금 모델

---

## License

TBD
