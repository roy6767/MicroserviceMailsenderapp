package se.hitract.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import se.hitract.model.MailgunResponse;
import se.hitract.model.enums.EntityType;
import se.hitract.service.mail.dto.MailRequestDTO;
import se.hitract.model.SentMail;
import se.hitract.repository.SentMailRepository;
import se.hitract.model.enums.SENT_MAIL_STATUS;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MailgunHttpService {

    private final RestClient restClient;
    private final String domain;
    private final String apiKey;
    private final SentMailRepository sentMailRepository;
    private final boolean testModeEnabled;
    private final Set<String> testModeAllowedEmails;

    public MailgunHttpService(RestClient.Builder builder,
                              @Value("${mailgun.api-key}") String apiKey,
                              @Value("${mailgun.domain}") String domain,
                              @Value("${mailgun.base-url}") String baseUrl,
                              @Value("${mail.test-mode.enabled:true}") boolean testModeEnabled,
                              @Value("${mail.test-mode.allowed-emails:}") String allowedEmailsCsv,
                              SentMailRepository sentMailRepository) {
        this.domain = domain;
        this.apiKey = apiKey;
        this.sentMailRepository = sentMailRepository;
        this.testModeEnabled = testModeEnabled;
        this.testModeAllowedEmails = Arrays.stream(allowedEmailsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());

        var httpClient = java.net.http.HttpClient.newBuilder()
                .version(java.net.http.HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        var requestFactory = new org.springframework.http.client.JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(30));

        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    throw new RuntimeException("Mailgun API error: " + response.getStatusCode());
                })
                .build();
    }

    public void send(MailRequestDTO request) {
        for (String recipient : request.getEmails()) {

            if (testModeEnabled
                    && !testModeAllowedEmails.contains(recipient.toLowerCase())
                    && !recipient.contains("hitract")) {
                log.warn("[TEST MODE] Skipping mail to '{}' — not in allowed list", recipient);
                continue;
            }

            MultiValueMap<String, Object> body = buildBody(request, recipient);

            try {
                MailgunResponse response = restClient.post()
                        .uri("/{domain}/messages", domain)
                        .headers(headers -> headers.setBasicAuth("api", apiKey))
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .body(body)
                        .retrieve()
                        .body(MailgunResponse.class);

                if (response != null) {
                    log.info("Mail sent: id={} message={} recipient={}", response.id(), response.message(), recipient);
                    logSentMail(request, recipient, SENT_MAIL_STATUS.SUCCESS, "");
                }
            } catch (Exception e) {
                log.error("Failed to send mail to {}: {}", recipient, e.getMessage());
                logSentMail(request, recipient, SENT_MAIL_STATUS.ERROR, e.toString());
                throw new RuntimeException("Mailgun delivery failure: " + e.getMessage(), e);
            }
        }
    }

    private MultiValueMap<String, Object> buildBody(MailRequestDTO request, String recipient) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("to", recipient);

        String personal = request.getPersonal() != null ? request.getPersonal() : "";
        body.add("from", personal + " <" + request.getFromMail() + ">");
        body.add("subject", request.getSubject());
        body.add("html", request.getContent());

        List<String> cc = request.getCc();
        if (cc != null) {
            List<String> filteredCc = testModeEnabled
                    ? cc.stream().filter(c -> testModeAllowedEmails.contains(c.toLowerCase())).toList()
                    : cc;
            if (!filteredCc.isEmpty()) {
                body.add("cc", String.join(",", filteredCc));
            }
        }

        String replyTo = request.getReplyTo();
        if (replyTo != null) {
            body.add("h:Reply-To", replyTo);
        }

        if (request.getMailAttachments() != null && !request.getMailAttachments().isEmpty()) {
            for (MailAttachment attachment : request.getMailAttachments()) {
                body.add("attachment", new ByteArrayResource(attachment.getData()) {
                    @Override
                    public String getFilename() {
                        return attachment.getFilename();
                    }
                });
            }
        }

        return body;
    }

    private void logSentMail(MailRequestDTO req, String recipient, SENT_MAIL_STATUS status, String error) {
        SentMail mail = new SentMail();
        mail.setEmail(recipient);
        mail.setStudentId(req.getStudentId());
        mail.setEntityId(req.getEntityId());
        mail.setMailType(req.getMailType());
        mail.setSentMailStatus(status);
        mail.setError(error);
        if (req.getEntityType() != null) {
            mail.setEntityType(EntityType.valueOf(req.getEntityType()));
        }
        try {
            sentMailRepository.save(mail);
        } catch (Exception dbEx) {
            log.error("DB audit write failed for recipient={} mailType={}: {}",
                    recipient, req.getMailType(), dbEx.getMessage());
        }
    }
}
