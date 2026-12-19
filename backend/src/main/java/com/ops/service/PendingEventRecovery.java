package com.ops.service;
import com.ops.model.ProcessingStatus;
import com.ops.repository.DeviceEventRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.slf4j.*;
@Component
public class PendingEventRecovery {
    private static final Logger log = LoggerFactory.getLogger(PendingEventRecovery.class);
    private final DeviceEventRepository events;
    private final RuleEvaluationService evaluation;
    public PendingEventRecovery(DeviceEventRepository events, RuleEvaluationService evaluation) {
        this.events = events; this.evaluation = evaluation;
    }
    @Async("applicationExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        for (Long id : events.findIdsByStatus(ProcessingStatus.PENDING)) {
            try { evaluation.evaluate(id); }
            catch (RuntimeException e) {
                log.error("Pending event recovery failed for {}", id, e);
                evaluation.markFailed(id);
            }
        }
    }
}
