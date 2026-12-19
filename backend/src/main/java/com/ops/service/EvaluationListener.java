package com.ops.service;
import org.slf4j.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.*;
@Component
public class EvaluationListener {
    private static final Logger log = LoggerFactory.getLogger(EvaluationListener.class);
    private final RuleEvaluationService evaluation;
    public EvaluationListener(RuleEvaluationService evaluation) { this.evaluation = evaluation; }
    @Async("applicationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onQueued(IngestionService.EventQueued event) {
        try { evaluation.evaluate(event.id()); }
        catch (Exception e) {
            log.error("Evaluation failed for event record {}", event.id(), e);
            evaluation.markFailed(event.id());
        }
    }
}
