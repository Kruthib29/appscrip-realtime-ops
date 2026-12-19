package com.ops.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity
@Table(name = "device")
@Getter @Setter
public class Device {
    @Id private String deviceId;
    private String name;
    private String location;
    @Enumerated(EnumType.STRING) private DeviceStatus status;
    private Instant lastSeenAt;
}
