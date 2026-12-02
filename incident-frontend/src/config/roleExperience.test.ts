import { describe, expect, it } from 'vitest';
import { getHomePath, getIncidentListScope, getPrimaryRole } from './roleExperience';

describe('role workspaces', () => {
    it.each([
        ['ROLE_ADMIN', '/users'],
        ['ROLE_MANAGER', '/dashboard'],
        ['ROLE_HELPDESK', '/incidents?status=NEW'],
        ['ROLE_ANALYST', '/incidents?mine=ASSIGNED'],
        ['ROLE_REPORTER', '/incidents?mine=REPORTED'],
    ])('routes %s to its own starting workspace', (role, home) => {
        expect(getHomePath([role])).toBe(home);
    });

    it('uses the highest privilege for accounts with multiple roles', () => {
        expect(getPrimaryRole(['ROLE_REPORTER', 'ROLE_ADMIN'])).toBe('ADMIN');
    });

    it('keeps the helpdesk list on reception and triage queues', () => {
        expect(getIncidentListScope('HELPDESK', new URLSearchParams('status=CLOSED'))).toEqual({ status: 'NEW' });
        expect(getIncidentListScope('HELPDESK', new URLSearchParams('status=TRIAGE'))).toEqual({ status: 'TRIAGE' });
    });

    it('applies personal list scopes even when URLs omit or override them', () => {
        expect(getIncidentListScope('ANALYST', new URLSearchParams('mine=REPORTED&status=INVESTIGATING')))
            .toEqual({ mine: 'ASSIGNED', status: 'INVESTIGATING' });
        expect(getIncidentListScope('REPORTER', new URLSearchParams('mine=ASSIGNED'))).toEqual({ mine: 'REPORTED' });
    });
});
