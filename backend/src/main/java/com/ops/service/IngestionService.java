package com.ops.service;
import com.ops.dto.*;
import com.ops.model.*;
import com.ops.repository.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.List;
@Service
public class IngestionService {
    private final DeviceRepository devices;
    private final DeviceEventRepository events;
    private final TransactionTemplate transactions;
    private final ApplicationEventPublisher publisher;
    private final LiveUpdates updates;
    public IngestionService(DeviceRepository devices, DeviceEventRepository events,
            TransactionTemplate transactions, ApplicationEventPublisher publisher, LiveUpdates updates) {
        this.devices = devices; this.events = events; this.transactions = transactions; this.publisher = publisher;
        this.updates = updates;
    }
    // Serialize batch inserts within this application instance. The database also enforces event ID uniqueness.
    public synchronized BatchResult ingest(List<EventRequest> batch) {
        return transactions.execute(tx -> {
            int accepted = 0, duplicates = 0;
            for (EventRequest request : batch) {
                if (events.existsByEventId(request.eventId())) { duplicates++; continue; }
                Device device = devices.findLocked(request.deviceId()).orElseGet(() -> {
                    Device created = new Device();
                    created.setDeviceId(request.deviceId());
                    created.setName(request.deviceId());
                    created.setStatus(DeviceStatus.ONLINE);
                    return created;
                });
                DeviceStatus previous = device.getLastSeenAt() == null ? null : device.getStatus();
                if (device.getLastSeenAt() == null || request.deviceTimestamp().isAfter(device.getLastSeenAt())) {
                    device.setLastSeenAt(request.deviceTimestamp());
                    device.setStatus(DeviceStatus.ONLINE);
                }
                devices.saveAndFlush(device);
                if (previous != device.getStatus()) updates.publish("DEVICE_STATUS", device);
                DeviceEvent event = new DeviceEvent();
                event.setEventId(request.eventId());
                event.setDeviceId(request.deviceId());
                event.setEventType(request.eventType());
                event.setDeviceTimestamp(request.deviceTimestamp());
                event.setIngestedAt(Instant.now());
                event.setPayloadJson(request.payload() == null ? null : request.payload().toString());
                event.setProcessingStatus(ProcessingStatus.PENDING);
                events.saveAndFlush(event);
                updates.publish("NEW_EVENT", event);
                publisher.publishEvent(new EventQueued(event.getId()));
                accepted++;
            }
            return new BatchResult(accepted, duplicates);
        });
    }
    public record EventQueued(Long id) {}
}
