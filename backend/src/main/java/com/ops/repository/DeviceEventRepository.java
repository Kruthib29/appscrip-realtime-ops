package com.ops.repository;
import com.ops.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;



public interface DeviceEventRepository extends JpaRepository<DeviceEvent, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from DeviceEvent e where e.id = :id")
    Optional<DeviceEvent> findLocked(@Param("id") Long id);
    @Query("select e.id from DeviceEvent e where e.processingStatus = :status order by e.id")
    List<Long> findIdsByStatus(@Param("status") ProcessingStatus status);
    boolean existsByEventId(String eventId);
}
