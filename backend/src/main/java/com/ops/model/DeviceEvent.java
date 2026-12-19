package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "device_event")
@Getter @Setter
public class DeviceEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true) private String eventId;
    @Column(nullable = false) private String deviceId;
    @Column(nullable = false) private String eventType;
    @Column(nullable = false) private Instant deviceTimestamp;
    @Column(nullable = false) private Instant ingestedAt;
    @Lob private String payloadJson;
    @Enumerated(EnumType.STRING) private ProcessingStatus processingStatus;
}
