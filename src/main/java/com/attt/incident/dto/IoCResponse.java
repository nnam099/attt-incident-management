package com.attt.incident.dto;

import com.attt.incident.entity.IoCType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class IoCResponse {
    private Long id;
    private IoCType type;
    private String value;
    private String description;
    private OffsetDateTime createdAt;
    @Builder.Default
    private List<String> correlatedIncidentCodes = Collections.emptyList();
}
