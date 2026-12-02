ALTER TABLE incidents
    ADD COLUMN reported_severity VARCHAR(20),
    ADD COLUMN triaged_at TIMESTAMP,
    ADD COLUMN duplicate_of_id BIGINT REFERENCES incidents(id),
    ADD COLUMN cycle_number INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN cycle_started_at TIMESTAMP,
    ADD CONSTRAINT ck_incident_distinct_duplicate CHECK (duplicate_of_id <> id),
    ADD CONSTRAINT ck_incident_cycle_number CHECK (cycle_number > 0);

-- Preserve the effective classification of cases that had already passed intake.
UPDATE incidents
SET cycle_started_at = created_at,
    reported_severity = severity,
    triaged_at = CASE WHEN status NOT IN ('NEW', 'TRIAGE')
                     THEN COALESCE(acknowledged_at, created_at) END;

ALTER TABLE incidents ALTER COLUMN cycle_started_at SET NOT NULL;
ALTER TABLE incident_tasks ADD COLUMN required BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE incident_cycles (
    id BIGSERIAL PRIMARY KEY,
    incident_id BIGINT NOT NULL REFERENCES incidents(id),
    cycle_number INTEGER NOT NULL CHECK (cycle_number > 0),
    started_at TIMESTAMP NOT NULL,
    resolve_due_at TIMESTAMP,
    resolved_at TIMESTAMP,
    closed_at TIMESTAMP,
    resolution_type VARCHAR(30),
    severity VARCHAR(20) NOT NULL,
    UNIQUE (incident_id, cycle_number)
);
CREATE INDEX idx_incident_cycles_resolved_at ON incident_cycles (resolved_at);
CREATE INDEX idx_incident_cycles_closed_at ON incident_cycles (closed_at);
CREATE INDEX idx_incidents_resolved_at ON incidents (resolved_at);
CREATE INDEX idx_incidents_closed_at ON incidents (closed_at);

ALTER TABLE sla_alert_history
    ADD COLUMN cycle_number INTEGER NOT NULL DEFAULT 1,
    DROP CONSTRAINT uq_sla_alert_history_incident_type_recipient,
    ADD CONSTRAINT uq_sla_alert_history_cycle_recipient
        UNIQUE (incident_id, cycle_number, alert_type, recipient_key);
