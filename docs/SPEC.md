# Itembay 공식 서비스 기획서 및 API 명세서 (v1.0)

본 문서는 공식 게임 웹 상점 **`Itembay`**의 비즈니스 정책, 보안 요구사항, 비기능 품질 기준 및 REST API 명세를 정의하는 단일 기준 문서(Single Source of Truth)입니다. 모든 기능 구현 및 운영 이슈 대응 시 본 명세서의 정책을 최우선 기준으로 삼습니다.

---

## 0. 공통 시스템 정책 및 비기능 요구사항

### 0.1 시간대 (Timezone) 기준
- 서비스의 모든 일자 경계 판정(출석 체크 일자, 쿠폰 발급 기간, 거래 내역 기간 검색 등)은 **대한민국 표준시 `Asia/Seoul` (KST, UTC+9)**을 기준으로 동작해야 한다.

### 0.2 인증 및 인가 (Authentication & Authorization)
- **인증 수단**: `Authorization: Bearer <AccessToken>` 헤더 기반 Stateless JWT 인증을 사용한다.
  - Access Token 유효기간: **30분** (`1,800,000ms`)
  - Refresh Token 유효기간: **14일** (`1,209,600,000ms`)
- **권한 등급 (`MemberRole`)**:
  - `USER`: 일반 게임 이용자
  - `ADMIN`: 운영팀 및 CS 관리자 (`/api/v1/admin/**` 접근 및 고객 주문/영수증 열람 가능)
- **소유권 검증 (Resource Ownership)**:
  - 개인 프로필, 지갑 잔액/거래 내역, **결제 영수증**, **주문 상세 내역** 등 개인 귀속 리소스는 **반드시 리소스 소유자 본인(또는 `ADMIN` 권한 보유자)만 조회·변경 가능**하다.
  - 인증된 사용자라도 타인의 리소스 ID로 접근을 시도할 경우 `403 Forbidden` (`ACCESS_DENIED`)을 반환해야 한다.

### 0.3 개인정보 보호 및 응답 보안 정책
1. **비밀번호 보호**: 비밀번호는 솔트(Salt)가 포함된 단방향 적응형 해시 알고리즘(`BCrypt` 등)으로 암호화하여 저장해야 한다. 평문 저장이나 솔트 없는 단순 해시(`MD5`, `SHA-256` 단독 해시 등) 저장은 엄격히 금지한다.
2. **복호화 대상 개인정보 암호화**: 고객 CS 및 환불 처리를 위해 원문 확인이 필요한 **휴대폰 번호(`phoneNumber`)**와 **환불 계좌번호(`refundAccountNumber`)**는 데이터베이스에 평문으로 저장할 수 없으며, 반드시 **양방향 대칭키 암호화(`AES-256` 등)**를 적용해 저장하고 인가된 조회 시에만 복호화해야 한다.
3. **API 응답 DTO 분리**: 모든 컨트롤러 응답은 전용 Response DTO로 변환하여 반환해야 한다. JPA Entity를 직접 직렬화하여 비밀번호 해시, 내부 상태값, 불필요한 연관 엔티티나 민감 개인정보가 응답 JSON에 노출되는 일이 없어야 한다.

### 0.4 공통 응답 포맷
```json
{
  "success": true,
  "code": "OK",
  "message": "성공",
  "data": { ... }
}
```
오류 발생 시 `success: false`와 함께 도메인 에러 코드(`code`), 사용자 안내 메시지(`message`), 적절한 HTTP 상태 코드(`400`, `401`, `403`, `404`, `409`, `500`)를 반환한다.

### 0.5 성능 및 트래픽 처리 기준
- 회원 1,000명 이상, 상품 500종 이상, 누적 주문 및 지갑 거래 내역이 **수만 건 이상 적재된 상태**에서도 목록/검색/뒷페이지 조회 API는 불필요한 반복 쿼리나 전체 테이블 스캔 없이 빠르게 응답해야 한다(목표 로컬 응답시간 `100ms` 이내, 요청당 고정된 최소 SQL 실행).
- 외부 연동 서버(PG 결제 서버, 인게임 우편함 서버)에 네트워크 지연(1~3초)이나 일시적 오류(HTTP 500)가 발생하더라도, 웹 상점 DB 커넥션 풀이 고갈되거나 데이터 정합성이 깨져서는 안 된다.

---

## 1. `member` 도메인 — 계정 · 인증 · 개인정보

### 1.1 비즈니스 정책
1. **회원가입 (`signup`)**:
   - 필수 입력: 이메일(`email`), 비밀번호(`password`, 8자 이상), 게임 닉네임(`gameNickname`, 2~20자), 휴대폰 번호(`phoneNumber`).
   - 선택 입력: 환불 은행명(`refundBankName`), 환불 계좌번호(`refundAccountNumber`).
   - 회원가입 완료 즉시 해당 회원 소유의 웹 캐시 지갑(`Wallet`, 초기 잔액 `0`원)이 함께 생성되어야 한다.
2. **회원 탈퇴 (`withdraw`) 및 재가입 정책**:
   - 전자상거래법 및 게임 운영 정책상 결제·주문·출석 이력을 보존해야 하므로, 탈퇴 시 레코드를 물리 삭제(`DELETE`)하지 않고 상태를 `WITHDRAWN`으로 변경하며 탈퇴 일시(`deletedAt`)를 기록하는 **논리 삭제(`Soft Delete`)**를 수행한다.
   - 탈퇴한 계정은 로그인이 불가능하며(`401` 또는 `403`), 캐시 선물의 수신자가 될 수 없다.
   - **동일 이메일 재가입 허용**: 이미 탈퇴(`deletedAt != null`) 처리된 회원이 과거에 사용하던 **동일한 이메일 주소로 신규 회원가입을 요청할 경우 정상 가입이 허용**되어야 한다. 이메일 중복 가입 제한은 현재 활성(`ACTIVE`, `deletedAt == null`) 상태인 회원에 대해서만 적용한다.
3. **내 정보 조회 및 수정**:
   - 본인 인증 토큰 기준으로 본인의 이메일, 게임 닉네임, 복호화된 휴대폰 번호 및 환불 계좌 정보, 가입일시를 조회한다.
   - 수정 API를 통해 게임 닉네임, 휴대폰 번호, 환불 은행명/계좌번호를 변경할 수 있다.

### 1.2 API 명세

| Method | URI | 권한 | 설명 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/signup` | Public | 신규 회원가입 및 기본 지갑 생성 |
| `POST` | `/api/v1/auth/login` | Public | 이메일/비밀번호 로그인 (Access + Refresh 발급) |
| `POST` | `/api/v1/auth/reissue` | Public | Refresh Token을 이용한 토큰 재발급 |
| `GET` | `/api/v1/members/me` | `USER`, `ADMIN` | 내 프로필 및 환불 계좌 정보 조회 |
| `PATCH` | `/api/v1/members/me` | `USER`, `ADMIN` | 내 프로필(닉네임, 연락처, 환불 계좌) 수정 |
| `DELETE` | `/api/v1/members/me` | `USER`, `ADMIN` | 회원 탈퇴 (`Soft Delete`) |

---

## 2. `wallet & payment` 도메인 — 웹 캐시 지갑 · 충전 결제 · 캐시 선물 · 영수증

### 2.1 비즈니스 정책
1. **지갑 잔액 불변식 (Balance Invariant)**:
   - 모든 회원의 웹 캐시 지갑 잔액(`Wallet.balance`)은 어떤 동시 요청 상황에서도 **절대 `0`원 미만(음수)이 될 수 없다.**
   - 모든 잔액 증감(충전, 선물 송금, 선물 수신, 상품 구매 차감) 시에는 변경 금액과 변경 후 잔액(`balanceAfter`)을 지갑 거래 원장(`WalletTransaction`)에 빠짐없이 기록해야 한다.
2. **웹 캐시 충전 요청 및 PG Webhook 처리**:
   - **충전 요청 (`POST /api/v1/payments/charges`)**:
     - 최소 충전 금액은 **`1,000`원 이상**, 최대 **`1,000,000`원 이하**이며, **`1,000`원 단위**로만 요청 가능하다.
     - 고유 주문번호(`merchantUid`)로 결제 대기(`READY` 또는 승인 요청) 레코드를 기록하고 외부 PG사에 결제 승인을 요청한다.
   - **PG 결제 완료 웹훅 (`POST /api/v1/payments/webhooks/pg`)**:
     - PG사로부터 결제 완료(`PAID`) 웹훅 수신 시, 결제 원장의 금액(`amount`)과 웹훅 통보 금액이 정확히 일치하는지 검증한 후 결제 상태를 완료(`PAID`)로 변경하고 회원 지갑에 캐시를 충전한다.
     - **중복 웹훅 멱등성 보장**: PG사의 타임아웃 재전송이나 네트워크 이슈로 **동일 결제 건(`merchantUid` / `pgTid`)의 웹훅이 연속 또는 동시에 2회 이상 수신되더라도, 결제 완료 처리·지갑 잔액 충전·거래 원장 생성은 정확히 단 1회만 반영**되어야 한다. 이미 처리된 결제 건의 중복 웹훅은 중복 충전 없이 정상(`200 OK`) 응답으로 무시 처리한다.
3. **유저 간 웹 캐시 선물하기 (`POST /api/v1/wallets/transfers`)**:
   - **자기 자신 선물 금지**: 발신자와 수신자가 동일한 경우(`senderId == receiverId`) 요청을 거부(`400 Bad Request`)한다.
   - **수신자 상태 검증**: 수신자가 존재하지 않거나 탈퇴(`WITHDRAWN` / `deletedAt != null`) 상태인 경우 선물할 수 없다.
   - **선물 금액 제한**: 1회 선물 금액은 **최소 `1,000` 캐시 이상, 최대 `500,000` 캐시 이하**여야 하며, **`100` 캐시 단위**여야 한다. (수수료 없음)
   - **동시 이체 안전성**: 발신자의 다중 동시 요청 시 잔액 초과 출금이 발생해서는 안 되며, 두 회원(`A ↔ B`)이 동시에 서로에게 캐시를 선물하는 교차 이체 상황에서도 **데드락(Deadlock) 없이** 정상 처리되어야 한다.
4. **지갑 거래 내역 조회 (`GET /api/v1/wallets/me/transactions`)**:
   - 본인의 지갑 거래 원장을 최신순(`id DESC` / `createdAt DESC`)으로 페이징 조회하며, 거래 유형(`CHARGE`, `PURCHASE`, `TRANSFER_OUT`, `TRANSFER_IN`) 및 조회 기간(`startDate ~ endDate`, KST 기준 일자 포함) 필터링을 지원한다.
   - 거래 내역이 20,000건 이상 누적된 회원이 뒷페이지를 조회하거나 기간 검색을 수행해도 지연 없이 빠르게 응답해야 한다.
5. **결제 영수증 단건 조회 (`GET /api/v1/payments/{paymentId}/receipt`)**:
   - 결제 상태, 결제 수단, PG 거래번호(`pgTid`), 결제 금액, 결제 일시, 결제자 이메일 및 환불 계좌 정보를 반환한다.
   - **열람 권한**: 오직 **결제한 회원 본인 또는 `ADMIN` 권한을 가진 운영자만** 조회할 수 있다. 타 회원이 조회 시도 시 `403 Forbidden`을 반환한다.

### 2.2 API 명세

| Method | URI | 권한 | 설명 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/wallets/me` | `USER`, `ADMIN` | 내 웹 캐시 지갑 잔액 조회 |
| `POST` | `/api/v1/payments/charges` | `USER`, `ADMIN` | 웹 캐시 충전 결제 요청 |
| `POST` | `/api/v1/payments/webhooks/pg` | Public (PG Callback) | PG사 결제 완료 웹훅 수신 및 지갑 충전 |
| `POST` | `/api/v1/wallets/transfers` | `USER`, `ADMIN` | 타 회원에게 웹 캐시 선물하기(이체) |
| `GET` | `/api/v1/wallets/me/transactions` | `USER`, `ADMIN` | 내 캐시 거래/충전 내역 페이징 조회 (`type`, `startDate`, `endDate`, `page`, `size`) |
| `GET` | `/api/v1/payments/{paymentId}/receipt` | 본인 또는 `ADMIN` | 결제 영수증 단건 상세 조회 |

---

## 3. `shop & order & coupon` 도메인 — 한정판 패키지 상점 · 주문 · 선착순 쿠폰

### 3.1 비즈니스 정책
1. **패키지 상품 목록 · 검색 · 상세 조회**:
   - 각 패키지 상품(`Product`)은 1개 이상의 인게임 구성 아이템(`PackageItem`: 아이템 코드, 아이템 이름, 지급 수량)을 포함한다.
   - 상품 목록 및 키워드 검색(`GET /api/v1/products`)은 현재 판매 중(`ON_SALE`)인 상품만 최신순으로 반환하며, 각 상품의 구성품(`items`) 목록을 함께 반환한다.
   - 상품 단건 상세 조회(`GET /api/v1/products/{productId}`) 시 상품의 조회수(`viewCount`)가 증가한다. 단, 한정판 패키지 오픈 직후 수천 건의 상세 조회 트래픽이 몰리더라도 조회수 갱신이 상품 구매(`purchase`) 트랜잭션과 락 경합을 일으키지 않아야 한다.
2. **선착순 한정 수량 쿠폰 발급 (`POST /api/v1/coupons/{couponEventId}/issue`)**:
   - 각 쿠폰 이벤트(`CouponEvent`)는 할인 방식(`FIXED` 정액 / `PERCENT` 정률), 할인 값(`discountValue`), 최소 주문 금액(`minOrderAmount`), 총 발급 한도 수량(`totalQuantity`), 발급 가능 기간(`startAt ~ endAt`, KST)을 가진다.
   - **수량 한도 엄수**: 동시 요청이 폭주하더라도 **총 발급 수량(`issuedQuantity`)은 `totalQuantity`를 단 1매도 초과할 수 없다.**
   - **1인 1매 제한**: 동일 회원은 하나의 쿠폰 이벤트에 대해 **최대 1매만** 발급받을 수 있다(따닥/동시 중복 요청 시에도 중복 발급 불가).
3. **한정판 패키지 구매 (`POST /api/v1/orders/purchase`)**:
   - 입력: `productId`, 구매 수량(`quantity`: 1회 `1 ~ 10`개), 선택적 보유 쿠폰 ID(`memberCouponId`), 수령할 인게임 캐릭터 ID(`gameCharacterId`).
   - **재고 차감 불변식**: 한정 수량 상품의 남은 재고(`Product.stock`)가 요청 수량보다 부족하면 구매할 수 없으며, 동시 구매 시에도 **재고는 절대 음수가 되거나 초기 재고를 초과하여 판매될 수 없다.**
   - **쿠폰 검증 및 할인 계산**:
     - `memberCouponId`가 전달된 경우: ① 구매자 본인 소유 쿠폰인지, ② 미사용(`ISSUED`) 상태인지, ③ 쿠폰 만료일시(`expiredAt`) 이전인지, ④ 원 주문 금액(`price * quantity`)이 쿠폰의 최소 주문 금액(`minOrderAmount`) 이상인지를 모두 검증하고 사용 완료(`USED`, `usedAt`) 처리한다.
     - 할인 적용 후 최종 결제 금액(`finalAmount`)은 `0`원 미만이 될 수 없다(`max(0, totalAmount - discountAmount)`).
   - **캐시 차감 및 주문 생성**: 구매자의 웹 캐시 지갑에서 `finalAmount`만큼 차감(원장 기록 포함)하고, 주문(`Order`) 및 주문 구성품 스냅샷(`OrderItem`)을 저장하며 상품 누적 판매량(`salesCount`)을 증가시킨다.
   - **인게임 우편함 아이템 발송 신뢰성**:
     - 구매 완료된 패키지 구성품은 외부 인게임 우편함 서버(`GameMailClient`)를 호출하여 유저의 `gameCharacterId` 우편함으로 발송한다.
     - 인게임 우편함 서버의 응답 지연·일시적 500 오류·웹 상점 서버 재시작 등의 장애가 발생하더라도, **캐시가 차감된 유효 주문의 아이템 발송이 유실되거나 중복 발송되지 않고 최종적 일관성(Eventual Consistency)을 보장**해야 한다.
4. **내 주문 목록 및 주문 상세 조회**:
   - `GET /api/v1/orders/me`: 본인의 주문 목록을 최신순 페이징 조회하며, 각 주문의 `OrderItem` 목록을 함께 포함한다.
   - `GET /api/v1/orders/{orderId}`: 특정 주문의 상세 정보 및 인게임 우편함 발송 상태를 조회한다. **주문자 본인 또는 `ADMIN` 권한 보유자만** 조회 가능하며, 타인이 조회할 경우 `403 Forbidden`을 반환한다.

### 3.2 API 명세

| Method | URI | 권한 | 설명 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/products` | Public | 판매 중인 패키지 상품 목록 및 키워드/카테고리 검색 (`keyword`, `category`, `page`, `size`) |
| `GET` | `/api/v1/products/{productId}` | Public | 패키지 상품 단건 상세 조회 (구성품 포함, 조회수 반영) |
| `POST` | `/api/v1/coupons/{couponEventId}/issue` | `USER`, `ADMIN` | 선착순 한정 수량 할인 쿠폰 발급 |
| `GET` | `/api/v1/coupons/me` | `USER`, `ADMIN` | 내 보유 쿠폰 목록 조회 |
| `POST` | `/api/v1/orders/purchase` | `USER`, `ADMIN` | 한정판 패키지 상품 구매 및 인게임 우편 발송 |
| `GET` | `/api/v1/orders/me` | `USER`, `ADMIN` | 내 주문 내역 페이징 조회 (`OrderItem` 포함) |
| `GET` | `/api/v1/orders/{orderId}` | 본인 또는 `ADMIN` | 주문 단건 상세 조회 |

---

## 4. `promotion` 도메인 — 웹 상점 7일 연속 출석 마일리지 & 실시간 참여 카운터

### 4.1 비즈니스 정책
1. **일일 출석 가능 기준 (`POST /api/v1/promotions/{promotionId}/check-in`)**:
   - 프로모션이 진행 중(`ACTIVE`, KST 기준 `startDate ~ endDate` 이내)일 때만 참여할 수 있다.
   - **KST(`Asia/Seoul`) 기준 하루(`00:00:00 ~ 23:59:59`)에 회원당 유효(`VALID`) 출석은 정확히 1회만** 가능하다.
   - 당일 이미 `VALID` 상태의 출석 기록이 존재하면 `409 Conflict` (`ALREADY_CHECKED_IN_TODAY`)를 반환한다. (단, 운영자에 의해 어뷰징 무효화 `INVALIDATED` 처리된 기록은 유효 출석으로 간주하지 않는다.)
2. **7일 연속 출석(`streakDay`) 산정 및 보상 규칙**:
   - 직전일(**KST 기준 `오늘 날짜 - 1일`**)에 해당 프로모션에 대한 본인의 **`VALID` 상태 출석 기록**이 존재하는지 확인한다.
   - **연속 인정 및 7일 사이클 규칙**:
     - 직전일 `VALID` 출석 기록이 **없거나**(첫 참여 또는 하루 이상 결석), 직전일 출석의 `streakDay`가 이미 **`7`일차였던 경우**: 오늘의 `streakDay`는 **`1`일차**로 시작(또는 리셋)된다.
     - 직전일 `VALID` 출석 기록이 존재하고 직전일 `streakDay`가 **`1 ~ 6`일차인 경우**: 오늘의 `streakDay`는 **`직전일 streakDay + 1`**이 된다.
   - **일차별 인게임 마일리지 보상**:
     - **`1 ~ 6`일차**: 기본 마일리지 아이템 **`100`P** (`ITEM_WEB_MILEAGE_100`) 인게임 우편함 발송
     - **`7`일차 달성**: 완주 스페셜 보너스 마일리지 **`1,000`P** (`ITEM_WEB_MILEAGE_1000`) 인게임 우편함 발송
   - 인게임 우편함 서버가 일시 지연되거나 오류가 발생하더라도 출석 체크 및 보상 지급이 유실되거나 중복 지급되어서는 안 된다.
3. **어뷰징 출석 무효화 (`POST /api/v1/admin/promotions/attendances/{attendanceId}/invalidate`)**:
   - `ADMIN` 운영자는 매크로·비정상 접근으로 판단된 출석 기록의 상태를 `INVALIDATED`로 변경하고 사유(`note`)를 기록할 수 있다.
   - 출석이 무효화되면 프로모션 배너에 노출되는 **총 유효 참여 출석 수(`participantCount`)에도 즉시(또는 정합성 있게) 차감 반영**되어야 한다.
4. **프로모션 배너 및 실시간 참여 카운터 (`GET /api/v1/promotions/{promotionId}/banner`)**:
   - 이벤트 제목, 기간, 안내 문구와 함께 해당 프로모션의 **누적 유효 출석 참여 건수(`participantCount`, `status == VALID` 기준)**를 실시간으로 반환한다.
   - **정합성 및 캐시 내구성**:
     - 출석 트랜잭션 롤백이나 운영자의 어뷰징 무효화(`INVALIDATED`) 발생 시에도 Redis 카운터/캐시 수치와 DB의 실제 `VALID` 출석 건수 간 정합성이 틀어지지 않아야 한다.
     - 자정(`00:00 KST`) 출석 초기화 직후처럼 캐시 만료(TTL 만료) 시점에 대량의 배너 조회 요청이 동시에 유입되더라도, 모든 요청이 동시에 DB `COUNT(*)` 쿼리를 실행하는 **`Cache Stampede` 현상을 방지**해야 한다.

### 4.2 API 명세

| Method | URI | 권한 | 설명 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/promotions/{promotionId}/check-in` | `USER`, `ADMIN` | 웹 상점 일일 출석 체크 및 마일리지 보상 수령 |
| `GET` | `/api/v1/promotions/{promotionId}/me` | `USER`, `ADMIN` | 내 프로모션 출석 이력 및 현재 연속 일차 조회 |
| `GET` | `/api/v1/promotions/{promotionId}/banner` | Public | 프로모션 배너 정보 및 실시간 총 유효 참여 수 조회 |
| `POST` | `/api/v1/admin/promotions/attendances/{attendanceId}/invalidate` | `ADMIN` | 어뷰징 출석 기록 무효화 처리 (`status = INVALIDATED`, `note` 기록) |
