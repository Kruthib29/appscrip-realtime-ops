package com.ops.service;
import com.ops.model.*;
import com.ops.repository.NotificationOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.*;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final AtomicBoolean simulateFailure = new AtomicBoolean(false);
    private final NotificationOutboxRepository outbox;
    private final LiveUpdates updates;
    public NotificationService(NotificationOutboxRepository outbox, LiveUpdates updates) {
        this.outbox = outbox; this.updates = updates;
    }
    public boolean setSimulateFailure(boolean fail) { simulateFailure.set(fail); return fail; }
    public boolean isSimulatingFailure() { return simulateFailure.get(); }
    @Transactional
    public void deliver(Long id) {
        NotificationOutbox item = outbox.findLocked(id).orElse(null);
        Instant now = Instant.now();
        if (item == null || item.getRetryCount() >= 5 || item.getNextRetryAt() == null
                || item.getNextRetryAt().isAfter(now)
                || (item.getStatus() != OutboxStatus.PENDING && item.getStatus() != OutboxStatus.FAILED)) return;
        try {
            send(item);
            item.setStatus(OutboxStatus.SENT);
            item.setNextRetryAt(null);
        } catch (RuntimeException e) {
            int retries = item.getRetryCount() + 1;
            item.setRetryCount(retries); item.setStatus(OutboxStatus.FAILED);
            item.setNextRetryAt(now.plusSeconds(10L * retries));
            log.warn("Notification {} failed on attempt {}", id, retries, e);
        }
        updates.publish("OUTBOX_UPDATED", item);
    }
    private void send(NotificationOutbox item) {
        if (simulateFailure.get()) throw new IllegalStateException("Simulated notification service outage");
        // Replace with a webhook client when integrating a delivery provider.
        log.info("Simulated delivery of notification {}", item.getId());
    }
}
