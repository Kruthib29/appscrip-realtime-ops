package com.ops.service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
@Component
public class LiveUpdates {
    public record Update(String type, JsonNode data) {}
    private final ApplicationEventPublisher publisher;
    private final ObjectMapper json;
    public LiveUpdates(ApplicationEventPublisher publisher, ObjectMapper json) {
        this.publisher = publisher; this.json = json;
    }
    public void publish(String type, Object value) {
        publisher.publishEvent(new Update(type, json.valueToTree(value)));
    }
}
