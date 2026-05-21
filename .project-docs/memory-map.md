# Project Memory Map — MicroserviceMailsenderapp

> Use this file instead of re-scanning the repo. Last updated: 2026-05-21.

---

## Identity

| Field | Value |
|---|---|
| Service name | micro-mail (hitract-mail-sender-microservice) |
| Group / artifact | com.micro / hitract-mail-sender-microservice |
| Version | 0.0.1-SNAPSHOT |
| Java | 21 (virtual threads enabled) |
| Spring Boot | 3.5.8 |
| Port | 8081 |
| Base package | se.hitract |
| Deploy target | DigitalOcean Kubernetes, 2 replicas |
| CI/CD | Azure Pipelines → DO registry |
| Git remote | (inferred: github.com/hitract org) |

---

## Entry Points

| Type | Location | Description |
|---|---|---|
| Queue consumer | `consumer/EmailConsumer.java` | Rqueue listener on `mail-events`, concurrency 20–50, 3 retries |
| HTTP endpoint | `controller/MailInternalController.java` | POST /api/internal/mail/send |
| Health | `controller/HealthController.java` | GET /api/healthcheck |
| DLQ | `consumer/EmailConsumer.java:44` | Rqueue listener on `mail-events-dlq` |

---

## Core Service Chain

```
EmailConsumer → MailRoutingService (switch/MAIL_TYPE) → MailSenderService (per-type logic)
  → MailContentBuilderService (Thymeleaf render) → MailgunHttpService (HTTP POST to Mailgun)
  → SentMailRepository.save() (MySQL audit)
```

---

## Mail Types (MAIL_TYPE enum — 23 values)

| Enum | Handler method |
|---|---|
| SPECIAL_M1 | sendM1() — Terms & conditions update |
| SPECIAL | sendSpecialMail() |
| PAYMENT_REPORT | sendPaymentReport() |
| PAYMENT_REPORT_NO_DATA | sendPaymentReportNoData() |
| STUDENT_SIGNIN | sendStudentSigInInMail() ← typo in name |
| STUDENT_SIGNUP | sendStudentSignUpMail() |
| COMPANY_SIGNIN | sendCompanySignInMail() |
| COMPANY_SIGNUP | sendCompanySignupUpMail() |
| HITCLUB_SIGNIN | sendHitClubSignupInMail() |
| HIT_CLUB_INVITE | sendHitClubInviteMail() |
| WEB_MEMBER_STATUS_CHANGED | sendWebMemberStatusChanged() |
| WEB_ORDER_PAYED | sendWebOrderPayed() — deduped |
| USER_PRODUCT_USED | sendUserProductUsed() — deduped |
| USER_PRODUCT_UN_USED | sendUserProductUnUsed() — @Async (broken retry!) |
| CONFIRM_EMAIL | confirmEmail() |
| RECEIPT | sendReceipt() — deduped |
| CONTACT_INFO | sendNewContactInfoMail() |
| HIT_CLUB_MEMBER_PAY | sendHitClubMemberPayMail() |
| ORDER_PAYED | sendOrderPayed() — @Async (broken retry!) |
| ERROR | sendErrorMail() |
| PAYPOUT_REPORT_NOT_MATCH | sendPayoutReportNotMatch() ← typo in enum name |
| CHAT_NOT_READ | sendChatGroupNotReadMail() |

---

## Key Files

| File | Role |
|---|---|
| `service/MailgunHttpService.java` | Mailgun REST client; `send()` = test-mode filter per recipient; `send2()` = env-based redirect |
| `service/MailSenderService.java` | 23 send methods; uses @Autowired field injection (inconsistent) |
| `service/MailRoutingService.java` | switch dispatch; injects MailContentBuilderService but never uses it |
| `service/MailContentBuilderService.java` | Thymeleaf rendering for all 24 templates |
| `service/mail/dto/MailRequestDTO.java` | God Object DTO for all 23 mail types |
| `model/SentMail.java` | JPA entity; extends CommonEntity (created/updated timestamps) |
| `repository/SentMailRepository.java` | existsByMailTypeAndEntityTypeAndEntityId() for dedup |
| `config/RqueueGlobalErrorLogger.java` | Rqueue middleware; extracts traceId, logs failures |
| `service/QrCodeService.java` | ZXing QR generation → base64 PNG |
| `service/util/HashIdUtil.java` | HashIds with salt "lalalahitRACT" |
| `service/PropertiesService.java` | isProd() env check |
| `resources/application.properties` | All config; env vars for Redis, MySQL, Mailgun |
| `resources/logback-spring.xml` | Logstash JSON format; INFO+ to console |
| `azure-pipelines.yml` | CI: mvn spring-boot:build-image → push to registry.digitalocean.com/hitract/ |
| `hitract-mailsender-app-microservice-deployment.yml` | K8s: 2 replicas, 100m–500m CPU, 512Mi–1Gi RAM |

---

## Configuration Variables (environment)

| Variable | Default | Purpose |
|---|---|---|
| ENVIRONMENT | (required) | prod/staging/dev |
| QUEUE_ENABLE | true | Enable Rqueue |
| HITRACT_REDIS_URL | localhost | Redis host |
| HITRACT_REDIS_PORT | 6379 | Redis port |
| HITRACT_REDIS_USERNAME | "" | Redis auth |
| HITRACT_REDIS_PASSWORD | "" | Redis auth |
| HITRACT_REDIS_USE_SSL | false | Redis TLS |
| HITRACT_MYSQL_DB_HOST | (required) | MySQL host |
| HITRACT_MYSQL_DB_PORT | (required) | MySQL port |
| HITRACT_MYSQL_DB_NAME | (required) | MySQL database |
| HITRACT_MYSQL_DB_USERNAME | username | MySQL auth |
| HITRACT_MYSQL_DB_PASSWORD | password | MySQL auth |
| HITRACT_MAILGUN_API_KEY | (required) | Mailgun API key |
| HITRACT_MAILGUN_DOMAIN | (required) | Mailgun domain |
| HITRACT_MAILGUN_URL | (required) | Mailgun base URL |
| MAIL_TEST_MODE | true | Enable test-mode filtering |
| MAIL_TEST_ALLOWED | (4 dev emails) | Allowed recipients in test mode |

---

## Dependencies (non-Boot)

| Dependency | Version | Purpose |
|---|---|---|
| rqueue-spring-boot-starter | 3.4.0-RELEASE | Redis message queue |
| mysql-connector-j | Boot-managed | JDBC driver |
| modelmapper | 3.2.0 | Object mapping |
| openpdf | 1.3.30 | PDF generation |
| checker-qual | 3.42.0 | @MonotonicNonNull annotation |
| hashids | 1.0.3 | ID obfuscation |
| zxing javase | 3.5.3 | QR code generation |
| logstash-logback-encoder | 8.0 | JSON structured logs |
| wiremock-standalone | 3.13.2 | Test dependency (unused — no WireMock tests) |

---

## Known Issues (critical → low)

1. **@Async + Rqueue** — `sendUserProductUnUsed` + `sendOrderPayed` marked @Async → failures never reach Rqueue retry
2. **No HTTP timeout** — Mailgun timeouts commented out in `MailgunHttpService` constructor
3. **ddl-auto=update** — Hibernate runs migrations on startup; should be Flyway + validate
4. **logSentMail() double-write** — logs N×N records for N-recipient sends
5. **No auth on /api/internal/mail/send** — open to any pod/process on port 8081
6. **Hardcoded personal emails** — `send2():174` has `"roy.biplobslu@gmail.com,metetrkn52@gmail.com"`
7. **HikariCP pool 10 vs 50 threads** — connection starvation under load
8. **show-sql=true** — verbose SQL in production logs
9. **God Object DTO** — MailRequestDTO carries fields for all 23 types
10. **Linear retry backoff** — multiplier=1, should be ≥2 for exponential
11. **send() vs send2() duplication** — ~90% code overlap
12. **MDC not cleared** — thread pool reuse leaks traceId between messages
13. **WireMock unused** — dependency present, zero tests
14. **Only 1 test** — contextLoads() only

---

## Templates (24 HTML files)

All in `src/main/resources/templates/mail/`

`mailFragments.html` (shared header/footer), `chatGroupNotReadMail.html`, `companySignInMail.html`, `companySignUpMail.html`, `confirmEmail.html`, `contactInfo.html`, `error.html`, `hitClubInviteMail.html`, `hitClubMemberPayMail.html`, `hitClubSignInMail.html`, `orderPayed.html`, `paymentReportMail.html`, `paymentReportMailNoData.html`, `payoutReportNotMatch.html`, `planetDelayedMail.html`, `sendM1.html`, `sendReceipt.html`, `specialMail.html`, `studentSignInMail.html`, `studentSignUpMail.html`, `userProductUnUsed.html`, `userProductUsed.html`, `webExternalMemberFragments.html`, `webMemberStatusChanged.html`, `webOrderPayed.html`

Note: `planetDelayedMail.html` has a template but no corresponding MAIL_TYPE case in the router.
