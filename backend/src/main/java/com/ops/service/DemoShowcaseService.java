package com.ops.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.dto.BatchResult;
import com.ops.dto.EventRequest;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class DemoShowcaseService {
    private final IngestionService ingestion;
    private final ObjectMapper json;

    public DemoShowcaseService(IngestionService ingestion, ObjectMapper json) {
        this.ingestion = ingestion;
        this.json = json;
    }

    public record ShowcaseResult(BatchResult normal, BatchResult duplicate, BatchResult spike) {}

    public ShowcaseResult run() {
        Instant now = Instant.now();
        List<EventRequest> normal = List.of(
            reading("normal-blr-01", "sensor-blr-01", now.minusSeconds(5), 32.0),
            reading("normal-blr-02", "sensor-blr-02", now.minusSeconds(5), 30.0)
        );
        BatchResult normalResult = ingestion.ingest(normal);
        BatchResult duplicateResult = ingestion.ingest(List.of(normal.get(0)));
        BatchResult spikeResult = ingestion.ingest(List.of(
            reading("spike-1", "sensor-blr-01", now.minusSeconds(3), 92.5),
            reading("spike-2", "sensor-blr-01", now.minusSeconds(2), 92.5),
            reading("spike-3", "sensor-blr-01", now.minusSeconds(1), 92.5)
        ));
        return new ShowcaseResult(normalResult, duplicateResult, spikeResult);
    }

    private EventRequest reading(String key, String device, Instant timestamp, double temperature) {
        // Stable IDs make repeated showcase clicks safe to retry.
        String id = UUID.nameUUIDFromBytes(("fleet-showcase-v1-" + key).getBytes(StandardCharsets.UTF_8)).toString();
        return new EventRequest(id, device, "READING", timestamp,
            json.createObjectNode().put("temperature", temperature).put("battery", 90));
    }
}
