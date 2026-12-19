package com.ops.repository;
import com.ops.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;



public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NotificationOutbox n where n.id = :id")
    Optional<NotificationOutbox> findLocked(@Param("id") Long id);
    @Query("select n.id from NotificationOutbox n where n.status in :statuses and n.retryCount < 5 and n.nextRetryAt <= :now order by n.id")
    List<Long> findDueIds(@Param("statuses") Collection<OutboxStatus> statuses, @Param("now") Instant now);
}
