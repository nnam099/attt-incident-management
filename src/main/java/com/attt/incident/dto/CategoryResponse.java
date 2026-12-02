package com.attt.incident.dto;

import com.attt.incident.entity.IncidentSeverity;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CategoryResponse {
    private Long id;
    private String name;
    private String description;
    private IncidentSeverity defaultSeverity;
}
