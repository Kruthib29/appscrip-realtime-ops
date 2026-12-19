package com.ops.scheduler;
import com.ops.repository.DeviceRepository;
import com.ops.service.RuleEvaluationService;
import org.slf4j.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
public class OfflineScheduler {
    private static final Logger log = LoggerFactory.getLogger(OfflineScheduler.class);
    private final DeviceRepository devices;
    private final RuleEvaluationService evaluation;
    public OfflineScheduler(DeviceRepository devices, RuleEvaluationService evaluation) {
        this.devices = devices; this.evaluation = evaluation;
    }
    @Scheduled(fixedDelayString = "${ops.offline-check-delay-ms:5000}")
    public void check() {
        devices.findAll().forEach(device -> {
            try { evaluation.checkOffline(device.getDeviceId()); }
            catch (Exception e) { log.error("Offline check failed for {}", device.getDeviceId(), e); }
        });
    }
}
