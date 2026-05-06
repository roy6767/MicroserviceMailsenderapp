package se.hitract.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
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
    private final PropertiesService propertiesService;


    public MailgunHttpService(RestClient.Builder builder,
                              @Value("${mailgun.api-key}") String apiKey,
                              @Value("${mailgun.domain}") String domain,
                              @Value("${mailgun.base-url}") String baseUrl,
                              @Value("${mail.test-mode.enabled:true}") boolean testModeEnabled,
                              @Value("${mail.test-mode.allowed-emails:}") String allowedEmailsCsv,
                              SentMailRepository sentMailRepository, PropertiesService propertiesService

    ) {
        this.domain = domain;
        this.apiKey = apiKey;
        this.sentMailRepository = sentMailRepository;
        this.testModeEnabled = testModeEnabled;
        this.testModeAllowedEmails = Arrays.stream(allowedEmailsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
        this.propertiesService = propertiesService;

        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory(
                        java.net.http.HttpClient.newBuilder()
                                .version(java.net.http.HttpClient.Version.HTTP_1_1)// Force HTTP 1.1
                                //.connectTimeout(java.time.Duration.ofSeconds(5))
                                .build()
                ))
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    throw new RuntimeException("Mailgun API Error: " + response.getStatusCode());
                })
                .build();
    }

    public void send(MailRequestDTO request) {

        for (String recipient : request.getEmails()) {

            if (testModeEnabled && !testModeAllowedEmails.contains(recipient.toLowerCase()) && !recipient.contains("hitract")) {
                log.warn("[TEST MODE] Skipping mail to '{}' — not in allowed list", recipient);
                continue;
            }

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("to", recipient);


            String personal = request.getPersonal() != null ? request.getPersonal() : "";
            body.add("from", personal + " <" + request.getFromMail() + ">");

            body.add("subject", request.getSubject());
            body.add("html", request.getContent());

            /**
             * !!!!
             * USE THIS COMMENTED OUT IN PRODUCTION AND DELETE
             * THE ONE UNDER IT, THIS IS TEMP SOLUTION ONLY
             * FOR TEST IN PRODUCTION IT SHOULD BE OTHER WISE
             */
            //                if (cc != null) {
            //                    for (String ccMail : cc) {
            //                        formData.add("cc", ccMail);
            //                    }
            // }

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

            // Attachment handling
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

            try {

                MailgunResponse response = restClient.post()
                        .uri("/{domain}/messages", domain)
                        .headers(headers -> headers.setBasicAuth("api", apiKey))
                        //.httpRequest(req -> req.timeout(java.time.Duration.ofSeconds(60)))
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .body(body)
                        .retrieve()
                        .body(MailgunResponse.class);

                if (response != null) {
                    log.info("WireMock/Mailgun Success: ID=%s Message=%s, mail sent to mail=%s%n", response.id(), response.message(), recipient);
                    try {
                        logSentMail(request, SENT_MAIL_STATUS.SUCCESS, "");
                    } catch (Exception dbEx) {
                        log.error("Mail sent successfully, but DB recording failed: {}", dbEx.getMessage());
                    }
                }
            } catch (Exception e) {
                log.error("Failed to send mail: {}", e.getMessage());
                try {

                    logSentMail(request, SENT_MAIL_STATUS.ERROR, e.toString());
                } catch (Exception dbException) {
                    log.error("Could not record failure to DB: " + dbException.getMessage());
                }
                throw new RuntimeException("Mailgun delivery failure: " + e.getMessage(), e);
            }
        }
    }

    public void send2(MailRequestDTO request) {
        boolean env = propertiesService.isProd();

        for (String recipient : request.getEmails()) {

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            // Set recipient based on environment
            if (env) {
                body.add("to", recipient);
            } else {
                body.add("to", "roy.biplobslu@gmail.com,metetrkn52@gmail.com");
            }

            String personal = request.getPersonal();
            body.add("from", personal + " <" + request.getFromMail() + ">");

            body.add("subject", request.getSubject());
            body.add("html", request.getContent());

            /**
             * !!!!
             * USE THIS COMMENTED OUT IN PRODUCTION AND DELETE
             * THE ONE UNDER IT, THIS IS TEMP SOLUTION ONLY
             * FOR TEST IN PRODUCTION IT SHOULD BE OTHER WISE
             */
            //                if (cc != null) {
            //                    for (String ccMail : cc) {
            //                        formData.add("cc", ccMail);
            //                    }
            // }

             List<String> cc = request.getCc();
             if (cc != null) { body.add("cc", String.join(",", cc)); }

            String replyTo = request.getReplyTo();
            if (replyTo != null) {
                body.add("h:Reply-To", replyTo);
            }

            // Attachment handling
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

            try {
                MailgunResponse response = restClient.post()
                        .uri("/{domain}/messages", domain)
                        .headers(headers -> headers.setBasicAuth("api", apiKey))
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .body(body)
                        .retrieve()
                        .body(MailgunResponse.class);

                if (response != null) {
                    System.out.printf("WireMock/Mailgun Success: ID=%s Message=%s%n", response.id(), response.message());
                    try {
                        logSentMail(request, SENT_MAIL_STATUS.SUCCESS, "");
                    } catch (Exception dbEx) {
                        log.error("Mail sent successfully, but DB recording failed: {}", dbEx.getMessage());
                    }
                }
            } catch (Exception e) {
                log.error("Failed to send mail: {}", e.getMessage());
                try {

                    logSentMail(request, SENT_MAIL_STATUS.ERROR, e.toString());
                } catch (Exception dbException) {
                    log.error("Could not record failure to DB: " + dbException.getMessage());
                }
                throw new RuntimeException("Mailgun delivery failure: " + e.getMessage(), e);
            }
        }
    }

    protected void logSentMail(MailRequestDTO req, SENT_MAIL_STATUS status, String error) {

        for (String email : req.getEmails()) {

            SentMail mail = new SentMail();

            mail.setEmail(email);
            mail.setStudentId(req.getStudentId());
            mail.setEntityId(req.getEntityId());
            mail.setMailType(req.getMailType());
            mail.setSentMailStatus(status);
            mail.setError(error);

            if (req.getEntityType() != null) {
                mail.setEntityType(EntityType.valueOf(req.getEntityType()));
            }

            sentMailRepository.save(mail);
        }
    }

    private HttpHeaders buildAttachmentHeaders(String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDispositionFormData("attachment", filename);
        return headers;
    }
}