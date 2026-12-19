package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "ops_rules")
@Getter @Setter
public class Rule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    @Enumerated(EnumType.STRING) private RuleType ruleType;
    private String metricKey;
    private String operator;
    private Double thresholdValue;
    private String targetEventType;
    private Long offlineTimeoutSeconds;
    private boolean enabled;
}
