ALTER TABLE incidents
    ADD COLUMN reported_title VARCHAR(255),
    ADD COLUMN reported_description TEXT,
    ADD COLUMN intake_department VARCHAR(100),
    ADD COLUMN service_owner_id BIGINT REFERENCES users(id),
    ADD COLUMN resolved_by BIGINT REFERENCES users(id),
    ADD COLUMN recovery_verified_at TIMESTAMP,
    ADD COLUMN escalated_at TIMESTAMP,
    ADD COLUMN escalation_acknowledged_at TIMESTAMP;

UPDATE incidents i SET intake_department = u.department FROM users u WHERE i.reported_by = u.id;
UPDATE incidents i SET resolved_by = (
    SELECT l.performed_by FROM incident_logs l
    WHERE l.incident_id = i.id AND l.action_type = 'STATUS_CHANGE' AND l.new_value = 'RESOLVED'
    ORDER BY l.id DESC LIMIT 1
) WHERE i.status = 'RESOLVED';

ALTER TABLE incident_attachments
    ADD COLUMN sha256 VARCHAR(64),
    ADD COLUMN evidence_source VARCHAR(500),
    ADD COLUMN collected_at TIMESTAMP,
    ADD CONSTRAINT ck_attachment_evidence_metadata CHECK (
        (sha256 IS NULL AND evidence_source IS NULL AND collected_at IS NULL) OR
        (sha256 IS NOT NULL AND evidence_source IS NOT NULL AND collected_at IS NOT NULL)
    );

ALTER TABLE incident_tasks ADD COLUMN waiver_reason VARCHAR(2000);

CREATE TABLE incident_follow_ups (
    id BIGSERIAL PRIMARY KEY,
    incident_id BIGINT NOT NULL REFERENCES incidents(id),
    cycle_number INTEGER NOT NULL,
    description TEXT NOT NULL,
    owner_id BIGINT NOT NULL REFERENCES users(id),
    due_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP,
    completion_note TEXT,
    UNIQUE (incident_id, cycle_number)
);
CREATE INDEX idx_incident_follow_up_owner ON incident_follow_ups (owner_id) WHERE completed_at IS NULL;
