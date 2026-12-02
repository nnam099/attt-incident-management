package com.attt.incident.repository;

import com.attt.incident.entity.IncidentFollowUp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IncidentFollowUpRepository extends JpaRepository<IncidentFollowUp, Long> {
    List<IncidentFollowUp> findByIncidentIdOrderByCycleNumberDesc(Long incidentId);
    List<IncidentFollowUp> findByOwnerIdAndCompletedAtIsNullOrderByDueAt(Long ownerId);
    org.springframework.data.domain.Page<IncidentFollowUp> findByCompletedAtIsNullOrderByDueAtAscIdAsc(
            org.springframework.data.domain.Pageable pageable);
    Optional<IncidentFollowUp> findByIdAndIncidentId(Long id, Long incidentId);
    long countByCompletedAtIsNullAndDueAtLessThanEqual(java.time.LocalDateTime now);
}
