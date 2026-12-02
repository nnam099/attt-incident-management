package com.attt.incident.dto;

import com.attt.incident.entity.IncidentSeverity;
import com.attt.incident.entity.IncidentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.List;
import com.attt.incident.entity.ResolutionType;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class IncidentResponse {
    private Long id;
    private long version;
    private String incidentCode;
    private String title;
    private String description; // sẽ được ẩn/che theo quyền ở tầng service
    private String affectedSystem;
    private String categoryName;
    private IncidentSeverity severity;
    private IncidentSeverity reportedSeverity;
    private String serviceOwnerUsername;
    private OffsetDateTime recoveryVerifiedAt;
    private OffsetDateTime escalatedAt;
    private OffsetDateTime escalationAcknowledgedAt;
    private boolean needsHandover;
    private boolean intakeAccessible;
    private Long categoryId;
    private OffsetDateTime triagedAt;
    private Long duplicateOfId;
    private boolean duplicate;
    private int cycleNumber;
    private OffsetDateTime cycleStartedAt;
    private IncidentStatus status;
    private String reportedByUsername;
    private String reportedByFullName;
    private String assignedToUsername;
    private String assignedToFullName;
    private OffsetDateTime detectedAt;
    private OffsetDateTime ackDueAt;
    private OffsetDateTime acknowledgedAt;
    private OffsetDateTime resolveDueAt;
    private OffsetDateTime resolvedAt;
    private OffsetDateTime closedAt;
    private ResolutionType resolutionType;
    private int riskScore;
    private String riskLevel;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private List<IoCResponse> iocs;
    private List<TaskResponse> tasks;
}
