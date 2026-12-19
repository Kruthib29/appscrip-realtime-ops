package com.ops.repository;
import com.ops.model.*;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
public interface RuleRepository extends JpaRepository<Rule, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rule r where r.id = :id")
    Optional<Rule> findLocked(@Param("id") Long id);
    List<Rule> findByEnabledTrue();
}
