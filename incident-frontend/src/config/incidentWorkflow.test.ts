import { describe, expect, it } from 'vitest';
import type { IncidentResponse } from '../types';
import { availableIncidentStatuses, requiresStatusNote } from './incidentWorkflow';

describe('incident workflow controls', () => {
    const incident = {
        status: 'INVESTIGATING',
        tasks: [{ required: true, isCompleted: false }],
    } as IncidentResponse;

    it('lets the assigned analyst start investigating only after intake is confirmed', () => {
        const assigned = { ...incident, status: 'NEW' as const, assignedToUsername: 'analyst_test' };
        const triaged = { ...assigned, status: 'TRIAGE' as const, triagedAt: '2026-12-02T09:41:00+07:00' };
        expect(availableIncidentStatuses(assigned, false, true)).toEqual([]);
        expect(availableIncidentStatuses(triaged, false, true)).toEqual(['INVESTIGATING']);
        expect(availableIncidentStatuses(triaged, false, false)).toEqual([]);
        expect(availableIncidentStatuses({ ...triaged, duplicate: true }, false, true)).toEqual([]);
    });

    it('requires recovery confirmation and a note for RECOVERED', () => {
        expect(availableIncidentStatuses(incident, false, true)).not.toContain('RECOVERED');
        expect(availableIncidentStatuses({
            ...incident, recoveryVerifiedAt: '2026-12-01T10:00:00+07:00',
        }, false, true)).toContain('RECOVERED');
        expect(requiresStatusNote('CONTAINED', 'RECOVERED')).toBe(true);
    });

    it('accepts a checklist item waived by management as accounted for', () => {
        expect(availableIncidentStatuses(incident, false, true)).not.toContain('RESOLVED');
        expect(availableIncidentStatuses({
            ...incident, tasks: [{ ...incident.tasks[0], waiverReason: 'Không có dịch vụ cần khôi phục' }],
        }, false, true)).toContain('RESOLVED');
    });
});
