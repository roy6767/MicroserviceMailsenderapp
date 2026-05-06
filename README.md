# Hitract Mail Sender Microservice

## 1. Overview

The Hitract Mail Sender is a specialized microservice responsible for handling all email-related operations within the Hitract ecosystem. It is designed to be a scalable, resilient, and decoupled component that consumes email requests from a message queue, processes them, and dispatches them through the Mailgun API.

This service leverages modern Java features, including virtual threads, to ensure high throughput and efficient handling of asynchronous email tasks. It supports a wide variety of email types, from transactional confirmations and notifications to marketing campaigns and system alerts.

### Key Objectives:
- **Decoupling:** Isolate email-sending logic from the main backend monolith.
- **Asynchronous Processing:** Handle email requests asynchronously using a message queue (Rqueue) to avoid blocking upstream services.
- **Scalability:** Utilize virtual threads and a microservice architecture to handle high volumes of email traffic.
- **Resilience:** Implement retry mechanisms and robust error handling to ensure reliable email delivery.
- **Maintainability:** Centralize all email templates, logic, and configurations in a single, focused service.

---

## 2. Features

- **Diverse Email Type Support:** Handles numerous predefined email types, including:
  - User confirmations and sign-ins
  - Payment receipts and reports
  - Event-related notifications (e.g., ticket QR codes)
  - System error alerts
  - Marketing and informational emails
- **Dynamic Content Generation:** Uses Thymeleaf templates to build rich, dynamic HTML email content.
- **PDF Attachments:** Generates and attaches PDF documents, such as receipts and event tickets with QR codes.
- **Message Queue Integration:** Consumes messages from Redis-backed Rqueue for robust and reliable request processing.
- **Virtual Threads:** Built on Java 21 and Spring Boot 3.2+ to leverage virtual threads for enhanced performance.
- **Mailgun Integration:** Uses the Mailgun API for sending emails, including support for CC, BCC, and reply-to headers.
- **Database Logging:** Records the status of every sent email (success or failure) in a MySQL database for auditing and tracking purposes.
- **Separated Error Logging:** Features a robust logging system that separates errors for easier debugging:
    - **General Errors:** All application-wide errors are logged to `logs/general-errors.log`.
    - **Rqueue Errors:** Specific failures within the Rqueue message processing pipeline are isolated in `logs/rqueue-errors.log`.

---

## 3. Technology Stack

- **Backend:** Java 21, Spring Boot 3.5.8
- **Messaging:** Rqueue, Redis
- **Database:** MySQL, Spring Data JPA, Hibernate
- **Emailing:** Mailgun API, Spring Mail
- **Templating:** Thymeleaf
- **PDF Generation:** OpenPDF
- **Build & Dependency Management:** Apache Maven
- **Utilities:** Lombok, ModelMapper, ZXing (for QR codes)

---

## 4. Getting Started

### Prerequisites
- **Java 21 JDK**
- **Apache Maven 3.8+**
- **Docker** (or local installations of the following):
  - **Redis:** For the message queue.
  - **MySQL:** For storing sent mail logs.

### Installation & Setup

1.  **Clone the repository:**
    ```bash
    git clone <repository-url>
    cd hitract-mail-sender-microservice
    ```

2.  **Configure Environment Variables:**
    This project uses environment variables for configuration. Create an `application.properties` file or configure your IDE's run environment with the following:
    ```properties
    # Server
    SERVER_PORT=8081

    # Redis
    REDIS_HOST=localhost
    REDIS_PORT=6379

    # MySQL Database
    HITRACT_MYSQL_DB_HOST=localhost
    HITRACT_MYSQL_DB_PORT=3306
    HITRACT_MYSQL_DB_NAME=your_db_name
    HITRACT_MYSQL_DB_USERNAME=your_username
    HITRACT_MYSQL_DB_PASSWORD=your_password

    # Mailgun
    MAILGUN_API_KEY=your_mailgun_api_key
    MAILGUN_DOMAIN=your_mailgun_domain
    MAILGUN_URL=https://api.mailgun.net/v3
    ```
    *Note: For local testing, the Mailgun URL can be pointed to a WireMock instance.*

### Build and Run

1.  **Build the project using Maven:**
    ```bash
    mvn clean install
    ```

2.  **Run the application:**
    ```bash
    java -jar target/hitract-mail-sender-microservice-0.0.1-SNAPSHOT.jar
    ```
    The service will start and begin listening for messages on the configured Rqueue queues.

---

## 5. Architecture & Logging

The service operates based on a simple consumer pattern:

1.  **Request Ingestion:** An external service (e.g., the main backend) publishes a `MailRequestDTO` payload to a specific Redis queue.
2.  **Message Consumption:** The `EmailConsumer` class, annotated with `@RqueueListener`, picks up the message from the queue.
3.  **Routing:** The `MailRoutingService` inspects the `MailType` of the DTO and delegates the request to the appropriate method in `MailSenderService`.
4.  **Processing:** `MailSenderService` orchestrates the email creation process. It collaborates with `MailContentBuilderService` to generate the HTML content from Thymeleaf templates.
5.  **Dispatch:** The fully constructed email request is handed off to `MailgunHttpService`, which makes the final API call to Mailgun to send the email.
6.  **Logging:** The application features a multi-tiered logging strategy configured in `logback-spring.xml`:
    - **Console:** All `INFO` level and higher logs are printed to the console for real-time monitoring.
    - **Sent Mail Database:** The final status of every email delivery attempt is recorded in the `sent_mail` table in the MySQL database.
    - **General Error File:** Any error logged across the application (at `ERROR` level) is captured in `logs/general-errors.log`.
    - **Rqueue Error File:** Errors caught by the global Rqueue middleware are exclusively logged to `logs/rqueue-errors.log` to isolate messaging infrastructure issues.

---

## 6. API and Payloads

Interaction with this service is primarily done via the message queue. The main payload is the `MailRequestDTO`.

**Example `MailRequestDTO` (conceptual JSON):**
```json
{
  "mailType": "CONTACT_INFO",
  "emails": ["example@example.com"],
  "contactInfoMailDTO": {
    "name": "John Doe",
    "email": "john.doe@example.com",
    "message": "Hello, I have a question."
  },
  // Other fields as needed by the mailType...
}
```

---

## 7. How to Contribute

We welcome contributions to improve the Hitract Mail Sender Microservice. If you'd like to contribute, please follow these steps:

1.  **Fork the repository.**
2.  **Create a new feature or bugfix branch.** (e.g., `feature/add-new-template` or `bugfix/fix-pdf-encoding`)
3.  **Make your changes.** Ensure you follow the existing code style and conventions.
4.  **Add or update tests** for your changes.
5.  **Submit a pull request** with a clear description of your changes and why they are needed.
