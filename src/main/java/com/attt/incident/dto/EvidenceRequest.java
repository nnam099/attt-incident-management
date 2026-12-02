package com.attt.incident.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;

public record EvidenceRequest(@NotBlank @Size(max = 500) String source,
                              @NotNull @PastOrPresent OffsetDateTime collectedAt) {}
