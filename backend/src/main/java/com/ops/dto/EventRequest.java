package com.ops.dto;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
public record EventRequest(@NotBlank @Size(max = 255) String eventId,
    @NotBlank @Size(max = 255) String deviceId, @NotBlank @Size(max = 255) String eventType,
    @NotNull Instant deviceTimestamp, JsonNode payload) {}
