import type { IncidentResponse, IncidentStatus, ResolutionType } from '../types';

export const resolutionLabels: Record<ResolutionType, string> = {
    TRUE_POSITIVE: 'Sự cố thực sự',
    FALSE_POSITIVE: 'Báo động giả',
    BENIGN: 'Hoạt động hợp lệ',
    NOT_APPLICABLE: 'Ngoài phạm vi SOC',
    DUPLICATE: 'Trùng hồ sơ',
};

export type StatusChangeValues = {
    newStatus: IncidentStatus;
    resolutionType?: ResolutionType;
    note?: string;
    impactSummary?: string;
    rootCauseAssessment?: string;
    followUp?: string;
    recoveryNotNeededReason?: string;
    followUpOwnerUsername?: string;
    followUpDueAt?: string;
};

const transitions: Record<IncidentStatus, IncidentStatus[]> = {
    NEW: ['CLOSED'],
    TRIAGE: ['INVESTIGATING', 'CLOSED'],
    INVESTIGATING: ['CONTAINED', 'RECOVERED', 'RESOLVED', 'TRIAGE'],
    CONTAINED: ['RECOVERED', 'INVESTIGATING'],
    RECOVERED: ['RESOLVED', 'INVESTIGATING'],
    RESOLVED: ['CLOSED', 'INVESTIGATING'],
    CLOSED: ['REOPENED'],
    REOPENED: ['INVESTIGATING', 'TRIAGE'],
};

export function availableIncidentStatuses(incident: IncidentResponse, privileged: boolean, assigned: boolean) {
    return transitions[incident.status].filter(next => {
        if (!privileged && !assigned) return false;
        if (!privileged && (next === 'CLOSED' || next === 'REOPENED' || next === 'TRIAGE' || incident.status === 'RESOLVED')) {
            return false;
        }
        if (next === 'INVESTIGATING') return incident.status === 'RESOLVED'
            || (!!incident.triagedAt && !!incident.assignedToUsername && !incident.needsHandover && !incident.duplicate);
        if (next === 'RECOVERED') return !!incident.recoveryVerifiedAt;
        if (next === 'RESOLVED') return !incident.tasks.some(task => task.required && !task.isCompleted && !task.waiverReason);
        return true;
    });
}

export function allowedResolutions(incident: IncidentResponse) {
    if (incident.duplicate) return ['DUPLICATE'] as const;
    return (Object.keys(resolutionLabels) as ResolutionType[]).filter(value => value !== 'DUPLICATE'
        && (value !== 'TRUE_POSITIVE' || incident.status === 'RESOLVED'));
}

export function requiresStatusNote(from: IncidentStatus, to?: IncidentStatus) {
    return to === 'RESOLVED' || to === 'CLOSED' || to === 'REOPENED' || to === 'RECOVERED'
        || (from === 'RESOLVED' && to === 'INVESTIGATING') || (from === 'INVESTIGATING' && to === 'TRIAGE');
}
