package com.attt.incident.repository;

import com.attt.incident.entity.IncidentAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentAttachmentRepository extends JpaRepository<IncidentAttachment, Long> {
    List<IncidentAttachment> findByIncidentId(Long incidentId);
    Optional<IncidentAttachment> findByIdAndIncidentId(Long id, Long incidentId);
}
