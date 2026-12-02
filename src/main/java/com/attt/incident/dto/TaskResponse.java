package com.attt.incident.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class TaskResponse {
    private boolean required;
    private String waiverReason;
    private Long id;
    private String taskName;
    @JsonProperty("isCompleted")
    private boolean isCompleted;
    private OffsetDateTime completedAt;
    private String completedByUsername;
    private String completedByFullName;
}
