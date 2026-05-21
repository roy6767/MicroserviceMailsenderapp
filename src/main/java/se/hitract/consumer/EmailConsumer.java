package se.hitract.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import se.hitract.service.mail.dto.MailRequestDTO;
import se.hitract.service.MailRoutingService;

@Component
@Slf4j
@RequiredArgsConstructor
public class EmailConsumer {

    private final MailRoutingService mailRoutingService;
    private final ObjectMapper objectMapper;

    @SqsListener("${sqs.queue.mail-events}")
    public void processEmail(Message<MailRequestDTO> message) {
        MailRequestDTO emailDto = message.getPayload();
        MDC.put("traceId", resolveTraceId(emailDto, message));

        try {
            if (emailDto.getEmails() == null) {
                log.warn("SWALLOWED: No recipient address for MailType {}. Skipping.", emailDto.getMailType());
                return;
            }
            mailRoutingService.routeEmail(emailDto);
        } catch (Exception e) {
            log.error("SYSTEM_ERROR: Attempt failed for {}. SQS will retry after visibility timeout.",
                    emailDto.getMailType(), e);
            throw e;
        } finally {
            MDC.clear();
        }
    }

    private String resolveTraceId(MailRequestDTO dto, Message<?> message) {
        if (dto.getTraceId() != null && !dto.getTraceId().isEmpty()) {
            return dto.getTraceId();
        }
        try {
            Object rawPayload = message.getHeaders().get("rawPayload");
            if (rawPayload instanceof String json) {
                String value = objectMapper.readTree(json).path("traceId").asText(null);
                if (value != null && !value.isEmpty()) return value;
            }
        } catch (Exception ignored) {
        }
        return "UNKNOWN";
    }
}
