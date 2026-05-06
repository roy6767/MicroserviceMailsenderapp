package se.hitract.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sonus21.rqueue.core.Job;
import com.github.sonus21.rqueue.core.middleware.Middleware;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import java.util.concurrent.Callable;

@Component
@Slf4j
@RequiredArgsConstructor
public class RqueueGlobalErrorLogger implements Middleware {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(Job job, Callable<Void> next) throws Exception {
        String rawMessage = job.getRqueueMessage().getMessage();
        String traceId = extractTraceId(rawMessage);
        MDC.put("traceId", traceId != null ? traceId : "UNKNOWN");
        if (traceId == null) {
            log.warn("CORRUPT_PAYLOAD: Could not parse traceId from message, deserialization will also fail. payload={}", rawMessage);
        }
        try {
            next.call();
        } catch (Exception e) {
            log.error("RQUEUE_FAILURE | queue={} payload={} error={}",
                    job.getRqueueMessage().getQueueName(),
                    rawMessage,
                    e.getMessage());
            throw e;
        } finally {
            MDC.remove("traceId");
        }
    }

    private String extractTraceId(String rawJson) {
        try {
            String value = objectMapper.readTree(rawJson).path("traceId").asText(null);
            return (value != null && !value.isEmpty()) ? value : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}