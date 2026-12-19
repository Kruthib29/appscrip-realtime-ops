package com.ops.repository;
import com.ops.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;


public interface DeviceRepository extends JpaRepository<Device, String> {
    long countByStatus(DeviceStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Device d where d.deviceId = :id")
    Optional<Device> findLocked(@Param("id") String id);
}
