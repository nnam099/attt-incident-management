package com.attt.incident.entity;

/** Restricts an incident list to records involving the current user. */
public enum IncidentMineScope {
    ASSIGNED,
    REPORTED,
    SERVICE_OWNER,
    ESCALATED
}
