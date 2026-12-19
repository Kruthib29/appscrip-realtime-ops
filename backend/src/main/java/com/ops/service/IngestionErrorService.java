package com.ops.service;
import com.ops.model.IngestionErrorLog;
import com.ops.repository.IngestionErrorLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.Instant;
@Service
public class IngestionErrorService {
    private final IngestionErrorLogRepository logs;
    public IngestionErrorService(IngestionErrorLogRepository logs) { this.logs = logs; }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(String payload, String message) {
        IngestionErrorLog log = new IngestionErrorLog();
        log.setRawPayload(payload); log.setErrorMessage(message); log.setOccurredAt(Instant.now());
        logs.save(log);
    }
}
