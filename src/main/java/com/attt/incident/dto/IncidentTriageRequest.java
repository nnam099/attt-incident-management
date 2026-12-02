package com.attt.incident.dto;

import com.attt.incident.entity.IncidentSeverity;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class IncidentTriageRequest {
    @NotNull private Long categoryId;
    @NotNull private IncidentSeverity severity;
    @Size(max = 255) private String affectedSystem;
    @Positive private Long duplicateOfId;
    @NotBlank @Size(max = 1500) private String note;
}
