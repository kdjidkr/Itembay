# Itembay — 공식 게임 웹 상점 서버 (v1.0)

`Itembay`는 모바일 앱스토어 인앱결제 수수료 절감 및 웹 전용 프로모션 제공을 위해 구축된 **공식 게임 웹 상점 백엔드 서버**입니다.
게임 이용자는 웹 상점에서 계정을 연동하고 웹 캐시를 충전·선물하며, 한정판 시즌 패키지와 선착순 할인 쿠폰을 이용해 인게임 우편함으로 즉시 아이템을 수령할 수 있습니다. 또한 매일 웹 상점 7일 연속 출석 이벤트를 통해 마일리지 보상을 받을 수 있습니다.

---

## 1. 기술 스택

| 분류 | 기술 |
| :--- | :--- |
| **Language & Runtime** | Java 21 |
| **Framework** | Spring Boot 3.4, Spring Security, Spring Validation |
| **Persistence & Cache** | Spring Data JPA (Hibernate 6), PostgreSQL 16, Redis 7 |
| **Auth** | JWT (Access Token / Refresh Token) |
| **Build & Infra** | Gradle, Docker Compose |

---

## 2. 패키지 구조

```text
com.itembay.shop
├── global
│   ├── common          # 공통 응답 래퍼(ApiResponse, PageResponse), BaseTimeEntity
│   ├── config          # Security, JPA, Redis, WebMvc 설정
│   ├── error           # 공통 예외(BusinessException), ErrorCode, GlobalExceptionHandler
│   ├── observability   # MDC TraceId 부여 및 요청별 실행 시간·SQL 쿼리 횟수 요약 로거
│   ├── security        # JWT 토큰 발급·검증 필터 및 인증 주체(AuthMemberPrincipal)
│   └── seed            # 대용량 로컬 시드 데이터 적재기 (유저·상품·거래 내역)
├── external
│   └── mock            # 로컬 개발/검증용 Fake PG 결제 서버 & Fake 인게임 우편함 서버
├── domain
│   ├── member          # 회원가입, 로그인, 토큰 재발급, 내 정보 조회/수정, 회원 탈퇴
│   ├── wallet          # 웹 캐시 지갑 조회, PG 충전/웹훅, 유저 간 캐시 선물, 거래 내역, 영수증
│   ├── shop            # 한정판 패키지 목록/검색/상세, 선착순 쿠폰 발급, 패키지 구매, 주문 조회
│   └── promotion       # 웹 상점 7일 연속 출석 체크, 어뷰징 무효화, 실시간 참여자 수 배너
└── ItembayServerApplication.java
```

---

## 3. 빠른 시작 (Local Setup)

### 3.1 인프라 실행 (PostgreSQL & Redis)

```bash
docker compose up -d
```

- PostgreSQL: `localhost:5432` (`DB: itembay`, `USER: itembay`, `PW: itembay`)
- Redis: `localhost:6379`

### 3.2 애플리케이션 실행 및 테스트

```bash
# 전체 테스트 실행
./gradlew test

# 로컬 서버 실행 (기본 포트: 8080)
./gradlew bootRun
```

> 로컬에 Java 21 이상 런타임(또는 IntelliJ 내장 JDK)이 설치되어 있어야 합니다. `JAVA_HOME` 지정이 필요한 경우 `JAVA_HOME=/path/to/jdk ./gradlew bootRun`으로 실행할 수 있습니다.

### 3.3 대용량 시드 데이터 적재 옵션

운영 환경과 유사한 데이터 볼륨(회원 1,000명, 패키지 상품 500개 및 구성품, 주문·지갑 거래 내역 20,000건 이상)을 로컬 DB에 빠르게 적재하려면 `seed` 설정을 활성화해 기동합니다.

```bash
./gradlew bootRun --args='--itembay.seed.enabled=true'
```

### 3.4 Fake 외부 연동 모듈 설정 (`external.mock`)

`src/main/resources/application.yml`의 `itembay.external.mock` 프로퍼티를 통해 외부 PG사 및 인게임 우편함 서버의 응답 지연 시간, 간헐적 오류율, 웹훅 중복 전송 시나리오를 제어할 수 있습니다.

```yaml
itembay:
  external:
    mock:
      pg:
        min-delay-ms: 100
        max-delay-ms: 300
        failure-rate: 0.0
        duplicate-webhook: false
      game-mail:
        min-delay-ms: 50
        max-delay-ms: 200
        failure-rate: 0.0
```

---

## 4. 관측 가능성 (Observability) 로그 포맷

모든 HTTP 요청에는 고유 `traceId`가 발급(또는 `X-Trace-Id` 헤더 승계)되어 응답 헤더와 전체 콘솔 로그에 자동 포함됩니다. 요청 처리가 끝날 때마다 아래 형식으로 **총 소요 시간(`ms`)과 해당 요청 중 실행된 총 SQL 쿼리 횟수(`sqlCount`)**가 한 줄로 출력됩니다.

```text
13:20:01.412 [http-nio-8080-exec-3] [traceId=a8f29c11] INFO  c.i.s.g.o.TraceIdAndSqlCountFilter - [REQ-SUMMARY] GET /api/v1/products -> status=200 | elapsed=48ms | sqlCount=3
```

---

## 5. 공식 기획서 및 협업 워크플로우

- **서비스 정책 및 API 명세서**: [docs/SPEC.md](docs/SPEC.md)
- **장애 대응 및 고도화 워크플로우**:
  1. 운영/CS 티켓 확인 및 GitHub Issue 등록
  2. 작업 브랜치 생성 (`fix/issue-번호-요약` 또는 `perf/issue-번호-요약`)
  3. `docs/SPEC.md`와 현재 코드 대조, 기존 동작 수도코드 정리 및 실패 재현 테스트 작성
  4. 원인 수정 및 회귀 테스트 검증
  5. `.github/PULL_REQUEST_TEMPLATE.md` 양식에 맞춰 원인·대안 비교·전후 개선 수치를 기록하여 PR 작성
