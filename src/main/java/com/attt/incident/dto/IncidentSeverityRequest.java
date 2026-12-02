package com.attt.incident.dto;

import com.attt.incident.entity.IncidentSeverity;
import jakarta.validation.constraints.*;

public record IncidentSeverityRequest(@NotNull IncidentSeverity severity,
                                      @NotBlank @Size(max = 1500) String note,
                                      @Size(max = 100) String serviceOwnerUsername) {}
