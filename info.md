
# MicroserviceMailsenderapp — Full Application Analysis

> Generated: 2026-05-21 | Branch: master | Commit: a1eae8a

---

## 1. What Is This Application and Why Does It Exist?

This is a **dedicated email-delivery microservice** for the Hitract platform — a Swedish sports/events/membership application. Its sole responsibility is receiving email-send requests and delivering them via the Mailgun API.

**Why a separate microservice for mail?**
- Decouples slow/unreliable third-party HTTP calls (Mailgun) from the main application's request lifecycle
- Enables independent scaling of email throughput without scaling the main app
- Centralises all email logic (templates, deduplication, retry) in one deployable unit
- Allows the main app to fire-and-forget via a message queue rather than blocking on SMTP/HTTP

---

## 2. What It Does and How

### Flow

```
[Main App / Other Services]
        │
        ▼
  Redis (Rqueue)               OR     POST /api/internal/mail/send
  queue: "mail-events"                (direct HTTP entry point)
        │
        ▼
  EmailConsumer (@RqueueListener)
  - 20–50 concurrent threads
  - 3 retries, 5 s backoff
  - DLQ: "mail-events-dlq"
        │
        ▼
  MailRoutingService.routeEmail()
  - switch on MAIL_TYPE (23 types)
        │
        ▼
  MailSenderService.sendXxx()
  - sets from/subject/content
  - calls MailContentBuilderService for HTML
        │
        ▼
  MailContentBuilderService
  - Thymeleaf template rendering
  - 24 HTML email templates
        │
        ▼
  MailgunHttpService.send() / send2()
  - REST POST to Mailgun API
  - test-mode filtering
  - attachment support
  - logs result to MySQL (SentMail table)
```

### Key Capabilities
| Feature | Mechanism |
|---|---|
| Async message queue | Rqueue 3.4.0 over Redis |
| Email delivery | Mailgun REST API (HTTP Basic Auth) |
| Template rendering | Thymeleaf (24 HTML templates) |
| Deduplication | DB check before send (receipt, order, ticket) |
| Language support | Swedish / English per mail type |
| QR code generation | ZXing 3.5.3, returned as base64 PNG |
| PDF attachments | OpenPDF 1.3.30 |
| ID obfuscation | HashIds (salt: lalalahitRACT) |
| Database audit trail | SentMail JPA entity, MySQL |
| Distributed tracing | MDC traceId in logs |
| Health checks | GET /api/healthcheck |
| Test mode | Filters recipients to an allowlist |
| Virtual threads | Java 21 + `spring.threads.virtual.enabled=true` |

---

## 3. Technology Stack and Rationale

| Technology | Version | Why |
|---|---|---|
| Java | 21 | Virtual threads (Project Loom) for high I/O concurrency without thread-per-request cost |
| Spring Boot | 3.5.8 | Convention-over-config, integrates all required starters |
| Spring Data JPA + Hibernate | Boot-managed | Audit trail persistence with minimal boilerplate |
| Spring Thymeleaf | Boot-managed | Server-side HTML template rendering for emails |
| Rqueue | 3.4.0-RELEASE | Redis-backed message queue with retry, DLQ, and concurrency built in |
| Redis | (external) | Rqueue backend; already in use by main Hitract app |
| MySQL | (external) | Shared database with main app for SentMail audit records |
| Mailgun | API | Reliable transactional email provider with detailed delivery tracking |
| ZXing | 3.5.3 | QR code generation for event tickets |
| OpenPDF | 1.3.30 | PDF receipt/report generation |
| HashIds | 1.0.3 | Obfuscates numeric entity IDs in email links |
| Logstash Logback | 8.0 | Structured JSON logging for centralised log aggregation |
| Docker + Buildpacks | Spring Boot plugin | Reproducible, layer-optimised container images |
| Kubernetes | (DigitalOcean) | 2-replica HA deployment with readiness/liveness probes |
| Azure Pipelines | CI/CD | Build → Docker push → K8s manifest publish |

---

## 4. Directory Structure

```
MicroserviceMailsenderapp/
├── .project-docs/               ← project memory map (see below)
│   └── memory-map.md
├── info.md                      ← this file
├── pom.xml                      ← Maven build (Java 21, SB 3.5.8)
├── azure-pipelines.yml          ← CI/CD: build Docker image, push to DO registry
├── hitract-mailsender-app-microservice-deployment.yml  ← K8s deployment
├── api-calls-hitract.txt        ← manual API test cases
├── logs/
│   ├── general-errors.log
│   └── rqueue-errors.log
└── src/
    ├── main/
    │   ├── java/se/hitract/
    │   │   ├── MicroMailApplication.java          ← Spring Boot entry point
    │   │   ├── config/
    │   │   │   └── RqueueGlobalErrorLogger.java   ← Rqueue error middleware
    │   │   ├── consumer/
    │   │   │   └── EmailConsumer.java             ← Rqueue listener (main + DLQ)
    │   │   ├── controller/
    │   │   │   ├── HealthController.java          ← /api/healthcheck
    │   │   │   └── MailInternalController.java    ← /api/internal/mail/send
    │   │   ├── exception/
    │   │   │   └── GlobalRestExceptionHandler.java
    │   │   ├── model/
    │   │   │   ├── CommonEntity.java              ← Base entity (created/updated)
    │   │   │   ├── SentMail.java                  ← DB audit entity
    │   │   │   ├── MailgunResponse.java           ← Record (API response)
    │   │   │   ├── HitMemberDTO.java
    │   │   │   ├── HitClubSmallPushDTO.java
    │   │   │   ├── ImageDTO.java
    │   │   │   ├── OrderDtoMS.java
    │   │   │   ├── OrderItemDtoMS.java
    │   │   │   ├── ProductOfferDtoMS.java
    │   │   │   ├── PaymentOptionIdDTO.java
    │   │   │   ├── AttachmentDTO.java
    │   │   │   ├── InputAttachmentDTO.java
    │   │   │   ├── domains/
    │   │   │   │   └── MAIL_TYPE.java             ← 23 mail type enum
    │   │   │   └── enums/
    │   │   │       ├── EntityType.java            ← 48 entity types
    │   │   │       ├── SENT_MAIL_STATUS.java      ← PENDING/SUCCESS/ERROR/REJECTED
    │   │   │       ├── HIT_MEMBER_STATUS.java     ← 24 membership statuses
    │   │   │       ├── LANGUAGE.java
    │   │   │       ├── PRODUCT_TYPE.java
    │   │   │       ├── AspectRatio.java
    │   │   │       └── SEX.java
    │   │   ├── repository/
    │   │   │   └── SentMailRepository.java        ← JPA repo with dedup query
    │   │   └── service/
    │   │       ├── MailRoutingService.java        ← switch dispatch (23 cases)
    │   │       ├── MailSenderService.java         ← per-type send logic (23 methods)
    │   │       ├── MailContentBuilderService.java ← Thymeleaf template rendering
    │   │       ├── MailgunHttpService.java        ← Mailgun HTTP client
    │   │       ├── MailAttachment.java
    │   │       ├── PropertiesService.java
    │   │       ├── QrCodeService.java             ← ZXing QR generation
    │   │       ├── mail/dto/
    │   │       │   ├── MailRequestDTO.java        ← God Object (all 23 types in one)
    │   │       │   ├── HitMemberMailDTO.java
    │   │       │   └── ContactInfoMailDTO.java
    │   │       └── util/
    │   │           └── HashIdUtil.java
    │   └── resources/
    │       ├── application.properties
    │       ├── logback-spring.xml
    │       └── templates/mail/                   ← 24 Thymeleaf HTML templates
    │           ├── mailFragments.html            ← shared header/footer
    │           └── [23 mail-type templates]
    └── test/
        └── java/se/hitract/
            └── MicroMailApplicationTests.java    ← context load only
```

---

## 5. Problems: System Design

### 5.1 `@Async` Breaks Rqueue Retry
**Files:** `MailSenderService.java:241,252`

`sendUserProductUnUsed()` and `sendOrderPayed()` are annotated `@Async`. When called from within the Rqueue consumer thread, `@Async` spawns a new thread and returns immediately. If sending fails in that new thread, the exception never propagates back to Rqueue — the message is silently marked successful and is never retried. The source code even has a comment acknowledging this but leaves the `@Async` in place.

**Fix:** Remove `@Async` from both methods. Rqueue's own concurrency (20–50 threads) already handles parallelism.

### 5.2 Two Nearly-Identical Send Methods
**File:** `MailgunHttpService.java:73,163`

`send()` and `send2()` share ~90% of code. The only real differences are how they handle test mode. `send2()` also uses `System.out.printf` instead of SLF4J, skips CC filtering in test mode, and has personal-name handling that assumes non-null. This violates DRY and makes every fix require two changes.

**Fix:** Unify into one method with a parameter or strategy object for env-aware recipient selection.

### 5.3 God Object DTO
**File:** `service/mail/dto/MailRequestDTO.java`

A single `MailRequestDTO` carries fields for all 23 mail types. Most fields are null for any given request. This makes the API contract completely untyped, allows invalid combinations silently, and causes NPEs when a field expected by a handler isn't set.

**Fix:** Use a sealed interface / discriminated union: `MailRequest` with 23 concrete subtypes, or at minimum group optional fields into nested DTOs.

### 5.4 No Authentication on Internal Endpoint
**File:** `controller/MailInternalController.java`

`POST /api/internal/mail/send` has no authentication, API key check, or network restriction in the application layer. Any process that can reach port 8081 can send arbitrary emails.

**Fix:** Add Spring Security with a static API key header check, or enforce network-level isolation at the K8s service/ingress level (ClusterIP-only is a partial mitigation but not sufficient).

### 5.5 `ddl-auto=update` in Production
**File:** `application.properties:43`

Hibernate `update` mode runs schema migrations on every startup. This is unpredictable: it can add columns but never removes them, leaves stale columns, and has caused production data loss in past incidents. It also adds startup time in proportion to schema size.

**Fix:** Use Flyway or Liquibase for controlled, versioned, reviewed migrations. Set `ddl-auto=validate`.

### 5.6 HikariCP Pool Size vs Consumer Concurrency Mismatch
**File:** `application.properties:38`, `EmailConsumer.java:22`

The Rqueue consumer runs 20–50 threads. Each thread that triggers a DB write (logSentMail) needs a connection. HikariCP pool is capped at 10. Under load, 40 threads will block waiting for connections, degrading throughput and causing cascading delays.

**Fix:** Increase pool size to at least 55 (`maximum-pool-size=55`), or decouple DB writes from the send path with a separate write queue.

### 5.7 No HTTP Timeout on Mailgun Client
**File:** `MailgunHttpService.java:61,136`

Both timeout configurations are commented out. If Mailgun hangs, the consumer thread is blocked indefinitely, consuming one of the 20–50 Rqueue worker threads until the OS-level TCP timeout fires (minutes to hours).

**Fix:** Uncomment and set `.connectTimeout(Duration.ofSeconds(5))` and `.httpRequest(req -> req.timeout(Duration.ofSeconds(30)))`.

### 5.8 No Exponential Backoff on Retries
**File:** `application.properties:18`

`rqueue.retry.backoff.multiplier=1` means all 3 retry attempts happen at 5 s intervals regardless of failure reason. If Mailgun is down, the service hammers it every 5 s. Exponential backoff (multiplier=2 → 5 s, 10 s, 20 s) reduces thundering-herd pressure.

**Fix:** Set `rqueue.retry.backoff.multiplier=2` or higher.

### 5.9 Hardcoded Personal Email in Source
**File:** `MailgunHttpService.java:174`

```java
body.add("to", "roy.biplobslu@gmail.com,metetrkn52@gmail.com");
```

Personal email addresses are hardcoded in production source code. Anyone with repository access sees them. If send2() is called in non-prod, real people receive emails.

**Fix:** Move to environment variable (`mail.test-mode.allowed-emails` already exists for this purpose).

---

## 6. Problems: Clean Code

### 6.1 Method Name Typos
- `sendStudentSigInInMail` → should be `sendStudentSignInMail` (double "In")  
- `PAYPOUT_REPORT_NOT_MATCH` → should be `PAYOUT_REPORT_NOT_MATCH`  
  These propagate into queue names, logs, and database records.

### 6.2 Meaningless Method Names
`send()` vs `send2()` — names convey nothing about the difference. The difference is test-mode strategy. Names like `sendWithTestModeFilter()` / `sendWithEnvFilter()` would self-document.

### 6.3 Mixed Injection Styles
`MailSenderService` uses `@Autowired` field injection. All other services use constructor injection. Field injection hides dependencies, makes testing without Spring impossible, and allows partial construction.

### 6.4 Dead Code
- `buildAttachmentHeaders()` method in `MailgunHttpService` is private and never called.
- `MailContentBuilderService` is injected into `MailRoutingService` but never used there.
- Commented-out CC loop appears identically in both `send()` and `send2()` with a `!!!!` warning — either remove the comment or resolve it.

### 6.5 Language Comparison Using Magic Strings
```java
request.getLanguage().equals("sv")
```
A `LANGUAGE` enum exists but isn't used for this comparison. If the string representation changes, this silently falls through to the else branch.

### 6.6 Empty Subject on Payout Report
```java
request.setSubject("");  // sendPayoutReportNotMatch
```
An empty string email subject is a deliverability problem (likely flagged as spam).

### 6.7 `buildContent()` Adds No Value
The method is a null-check wrapper around a `Supplier.get()`. The null check throws for an impossible state (emails already checked by the consumer). Remove the abstraction; call `contentSupplier.get()` directly.

### 6.8 `show-sql=true` in Production
Logs every SQL statement, bloating log volume, leaking schema details, and degrading performance under load.

### 6.9 `System.out.printf` in `send2()`
Line 225 uses `System.out.printf` instead of SLF4J. This bypasses all logging configuration (levels, JSON encoding, appenders) and cannot be suppressed or redirected to a log aggregator.

---

## 7. Problems: Resource Utilisation and Memory

### 7.1 Attachment Bytes Held in Heap
**File:** `MailgunHttpService.java:122`

`ByteArrayResource` wraps `attachment.getData()` — raw bytes in heap memory. For PDF attachments this could be megabytes per concurrent send. With 50 concurrent threads each holding a large attachment, heap pressure escalates quickly. No size limit is enforced.

**Fix:** Stream attachments from a URL or temporary file rather than holding full content in `byte[]`. Enforce a max attachment size at the controller.

### 7.2 `logSentMail()` Double-Counts Recipients
**File:** `MailgunHttpService.java:245`

The `send()` method iterates per-recipient and calls `logSentMail(request, ...)` once per recipient. But `logSentMail()` itself iterates over `req.getEmails()` again and saves a record per email. For a 5-recipient send: 5 outer iterations × 5 inner iterations = 25 DB writes instead of 5.

**Fix:** Pass the specific recipient being logged, not the whole request.

### 7.3 RestClient Created Per-Bean (OK) But Connection Not Pooled Explicitly
`HttpClient.newBuilder()` creates a new HTTP client. By default it uses a connection pool, but with HTTP/1.1 forced, keep-alive pooling is connection-limited. Under 50 concurrent threads, this can exhaust file descriptors. Consider creating a single shared `HttpClient` instance with explicit thread pool and connection limits.

---

## 8. Problems: Debugging and Observability

### 8.1 DLQ Listener Loses Type Information
**File:** `EmailConsumer.java:44`

```java
public void logDeadLetterMessages(Object emailDto) {
    String jsonFailure = objectMapper.writeValueAsString(emailDto);
```

The DLQ listener accepts `Object` and re-serialises it. Depending on how Rqueue stores the dead letter, the re-serialised form may not match the original payload, and type information is lost. The log entry says "FINAL_FAILURE_JSON" but the content may be a generic map, not the original `MailRequestDTO`.

### 8.2 MDC Not Cleared Between Queue Messages
The consumer sets `MDC.put("traceId", ...)` in `MailInternalController` but Rqueue reuses threads (thread pool). If MDC isn't cleared after each message, the traceId from a previous message leaks into subsequent messages on the same thread.

### 8.3 Error Swallowing in Consumer
```java
if (emailDto.getEmails() == null) {
    log.warn("SWALLOWED: No recipient...");
    return;  // not retried, not DLQ'd
}
```
A null email list silently drops the message with only a warn log. There is no alert, no metric, no DLQ routing. This event is unrecoverable and invisible.

### 8.4 No Metrics or Health Indicators
No Micrometer/Actuator metrics for: queue depth, send success/failure rate, Mailgun API latency, DB write latency. The only observable signal is log lines. Operating without metrics makes capacity planning and incident response guesswork.

---

## 9. Problems: Testing

### 9.1 Only One Test — Context Load
`MicroMailApplicationTests.java` has a single `contextLoads()` test. It verifies Spring context starts but nothing else. Zero coverage of:
- Template rendering
- Mailgun HTTP client behaviour
- Deduplication logic
- Routing correctness
- Test-mode filtering
- Error handling paths

### 9.2 WireMock Present but Unused
`wiremock-standalone 3.13.2` is a test dependency but no WireMock-based tests exist. The intent was clearly to mock Mailgun, but it was never implemented. This is wasted dependency weight.

### 9.3 No Integration Tests for Consumer
The Rqueue consumer is untested. No test verifies that publishing to `mail-events` triggers the correct handler.

### 9.4 No Deduplication Tests
The dedup logic in `sendReceipt()`, `sendWebOrderPayed()`, `sendUserProductUsed()` is business-critical but completely untested. A regression would result in duplicate emails to users.

---

## 10. What Could Be Done Better (Prioritised)

| Priority | Area | Change |
|---|---|---|
| Critical | `@Async` on Rqueue handlers | Remove — silent failure, no retry |
| Critical | HTTP timeouts | Uncomment / set connect + read timeouts |
| Critical | `ddl-auto=update` | Replace with Flyway |
| High | Authentication on internal endpoint | Add API key header check |
| High | Hardcoded personal emails in source | Move to env var |
| High | HikariCP/consumer concurrency mismatch | Increase pool or reduce concurrency |
| High | Unified send method | Merge `send()` + `send2()` |
| High | `logSentMail()` double-write bug | Fix to log specific recipient only |
| Medium | God Object DTO | Split `MailRequestDTO` per mail type group |
| Medium | Exponential backoff | Set multiplier to 2 |
| Medium | Language enum usage | Replace `.equals("sv")` with enum constant |
| Medium | `show-sql=true` | Disable in prod profile |
| Medium | Metrics | Add Micrometer actuator endpoints |
| Medium | MDC cleanup | `MDC.clear()` in a finally block per message |
| Low | Method name typos | Fix `SigInIn`, `PAYPOUT` |
| Low | Dead code removal | `buildAttachmentHeaders()`, unused `MailContentBuilderService` in router |
| Low | Tests | Unit tests for dedup, routing, template rendering; WireMock for Mailgun |
| Low | Empty payout subject | Add a meaningful default subject |

---

## 11. Dependency Notes

- `spring-boot-starter-mail` is included but not used — all sending goes through Mailgun's HTTP API, not JavaMailSender.
- `spring-boot-starter-web-services` is a SOAP dependency that appears unused in this REST/queue service.
- `checker-qual` is a compile-time annotation library; its only visible use is `@MonotonicNonNull` on one parameter in `MailRoutingService`. Adds ~500 KB for minimal benefit.
- `openpdf` and `modelmapper` may be used in services not fully visible, but neither was referenced in the audited source files.
