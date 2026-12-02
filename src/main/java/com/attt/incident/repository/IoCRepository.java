package com.attt.incident.repository;

import com.attt.incident.entity.IoC;
import com.attt.incident.entity.IoCStatus;
import com.attt.incident.entity.IoCType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IoCRepository extends JpaRepository<IoC, Long> {

    boolean existsByIncidentIdAndTypeAndValueIgnoreCaseAndStatus(
            Long incidentId, IoCType type, String value, IoCStatus status);

    @Query("""
            SELECT DISTINCT incident.incidentCode
            FROM IoC ioc
            JOIN ioc.incident incident
            LEFT JOIN incident.assignedTo assignee
            WHERE ioc.status = com.attt.incident.entity.IoCStatus.ACTIVE
              AND ioc.type = :type
              AND LOWER(ioc.value) = LOWER(:value)
              AND incident.id <> :incidentId
              AND (:allCases = TRUE OR assignee.id = :assigneeId)
            ORDER BY incident.incidentCode ASC
            """)
    List<String> findCorrelatedIncidentCodes(
            @Param("type") IoCType type,
            @Param("value") String value,
            @Param("incidentId") Long incidentId,
            @Param("allCases") boolean allCases,
            @Param("assigneeId") Long assigneeId);
}
