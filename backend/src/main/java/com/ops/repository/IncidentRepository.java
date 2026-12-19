package com.ops.repository;
import com.ops.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    long countByStatus(IncidentStatus status);
    @Query("select i.deviceId from Incident i where i.id = :id")
    Optional<String> findDeviceId(@Param("id") Long id);
    Optional<Incident> findFirstByDeviceIdAndRuleIdAndStatusIn(String deviceId, Long ruleId, Collection<IncidentStatus> statuses);
}
