package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "rule_evaluation_log")
@Getter @Setter
public class RuleEvaluationLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String eventId;
    private String deviceId;
    private Long ruleId;
    private String ruleName;
    private boolean matched;
    @Lob private String reason;
    private Instant evaluatedAt;
}
