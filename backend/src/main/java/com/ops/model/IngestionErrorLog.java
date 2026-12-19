package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "ingestion_error_log")
@Getter @Setter
public class IngestionErrorLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Lob private String rawPayload;
    @Lob private String errorMessage;
    private Instant occurredAt;
}
