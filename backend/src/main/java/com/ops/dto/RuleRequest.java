package com.ops.dto;
import com.ops.model.RuleType;
import jakarta.validation.constraints.*;
public record RuleRequest(@NotBlank @Size(max = 255) String name, @NotNull RuleType ruleType,
    @Size(max = 255) String metricKey, String operator, Double thresholdValue,
    @Size(max = 255) String targetEventType, @Positive Long offlineTimeoutSeconds, Boolean enabled) {}
