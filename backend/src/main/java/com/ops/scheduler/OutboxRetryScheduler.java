package com.ops.scheduler;
import com.ops.repository.NotificationOutboxRepository;
import com.ops.model.OutboxStatus;
import com.ops.service.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.*;
import java.time.Instant;
import java.util.List;
@Component
public class OutboxRetryScheduler {
    private static final Logger log = LoggerFactory.getLogger(OutboxRetryScheduler.class);
    private final NotificationOutboxRepository outbox;
    private final NotificationService notifications;
    public OutboxRetryScheduler(NotificationOutboxRepository outbox, NotificationService notifications) {
        this.outbox = outbox; this.notifications = notifications;
    }
    @Scheduled(fixedDelay = 10000)
    public void retry() {
        List<Long> ids = outbox.findDueIds(List.of(OutboxStatus.PENDING, OutboxStatus.FAILED), Instant.now());
        for (Long id : ids) {
            try { notifications.deliver(id); }
            catch (RuntimeException e) { log.error("Outbox processing failed for {}", id, e); }
        }
    }
}
