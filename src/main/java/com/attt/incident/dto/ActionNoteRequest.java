package com.attt.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActionNoteRequest(@NotBlank @Size(max = 2000) String note) {}
