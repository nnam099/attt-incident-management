package com.attt.incident.dto;

import com.attt.incident.entity.IncidentFollowUp;
import com.attt.incident.util.IncidentTime;
import java.time.OffsetDateTime;

public record IncidentFollowUpResponse(Long id, Long incidentId, String incidentCode,
        int cycleNumber, String description, String ownerUsername, boolean ownerEnabled, OffsetDateTime dueAt,
        OffsetDateTime completedAt, String completionNote) {
    public static IncidentFollowUpResponse from(IncidentFollowUp task) {
        return new IncidentFollowUpResponse(task.getId(), task.getIncident().getId(),
                task.getIncident().getIncidentCode(), task.getCycleNumber(), task.getDescription(),
                task.getOwner().getUsername(), task.getOwner().isEnabled(), IncidentTime.offset(task.getDueAt()),
                IncidentTime.offset(task.getCompletedAt()), task.getCompletionNote());
    }
}
