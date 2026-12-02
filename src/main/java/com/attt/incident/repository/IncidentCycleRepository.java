package com.attt.incident.repository;

import com.attt.incident.entity.IncidentCycle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface IncidentCycleRepository extends JpaRepository<IncidentCycle, Long> {
    @Query("select c from IncidentCycle c where c.resolvedAt between :start and :end or c.closedAt between :start and :end")
    List<IncidentCycle> findCompletedInPeriod(LocalDateTime start, LocalDateTime end);
}
