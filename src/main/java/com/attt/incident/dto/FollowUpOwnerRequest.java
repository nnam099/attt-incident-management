package com.attt.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FollowUpOwnerRequest(@NotBlank @Size(max = 100) String username) {}
