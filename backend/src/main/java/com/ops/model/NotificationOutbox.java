package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "notification_outbox")
@Getter @Setter
public class NotificationOutbox {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long incidentId;
    private String channel;
    @Lob private String payload;
    @Enumerated(EnumType.STRING) private OutboxStatus status;
    private int retryCount;
    private Instant nextRetryAt;
}
