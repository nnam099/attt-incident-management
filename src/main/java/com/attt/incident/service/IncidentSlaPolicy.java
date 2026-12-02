package com.attt.incident.service;

import com.attt.incident.entity.IncidentSeverity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class IncidentSlaPolicy {
    @Value("${app.sla.resolve.critical-hours:4}") private int critical = 4;
    @Value("${app.sla.resolve.high-hours:24}") private int high = 24;
    @Value("${app.sla.resolve.medium-hours:48}") private int medium = 48;
    @Value("${app.sla.resolve.low-hours:72}") private int low = 72;

    public LocalDateTime resolutionDeadline(LocalDateTime start, IncidentSeverity severity) {
        return start.plusHours(hours(severity));
    }

    public LocalDateTime acknowledgementDeadline(LocalDateTime start, IncidentSeverity severity) {
        return start.plusHours(Math.max(1, hours(severity) / 4));
    }

    private int hours(IncidentSeverity severity) {
        return Math.max(1, switch (severity) {
            case CRITICAL -> critical;
            case HIGH -> high;
            case MEDIUM -> medium;
            case LOW -> low;
        });
    }
}
