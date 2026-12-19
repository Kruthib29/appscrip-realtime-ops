package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "incident")
@Getter @Setter
public class Incident {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String deviceId;
    private Long ruleId;
    private String ruleName;
    @Enumerated(EnumType.STRING) private IncidentStatus status;
    private String severity;
    private String summary;
    private long occurrenceCount;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;
}
