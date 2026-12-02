export type IncidentStatus = 'NEW' | 'TRIAGE' | 'INVESTIGATING' | 'CONTAINED' | 'RECOVERED' | 'RESOLVED' | 'CLOSED' | 'REOPENED';
export type IncidentSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type ResolutionType = 'TRUE_POSITIVE' | 'FALSE_POSITIVE' | 'BENIGN' | 'NOT_APPLICABLE' | 'DUPLICATE';
export type IoCType = 'IPV4' | 'DOMAIN' | 'URL' | 'MD5_HASH' | 'SHA256_HASH' | 'EMAIL_ADDRESS' | 'FILE_PATH';

export interface IoCResponse {
    id: number;
    type: IoCType;
    value: string;
    description?: string;
    createdAt: string;
    correlatedIncidentCodes?: string[];
}

export interface TaskResponse {
    id: number;
    required: boolean;
    waiverReason?: string;
    taskName: string;
    isCompleted: boolean;
    completedAt?: string;
    completedByUsername?: string;
    completedByFullName?: string | null;
}

export interface IncidentResponse {
    id: number;
    version: number;
    incidentCode: string;
    title: string;
    description: string;
    affectedSystem: string;
    categoryName: string;
    categoryId?: number;
    severity: IncidentSeverity;
    reportedSeverity?: IncidentSeverity;
    serviceOwnerUsername?: string;
    recoveryVerifiedAt?: string;
    escalatedAt?: string;
    escalationAcknowledgedAt?: string;
    needsHandover: boolean;
    intakeAccessible: boolean;
    triagedAt?: string;
    duplicate: boolean;
    duplicateOfId?: number;
    cycleNumber: number;
    cycleStartedAt: string;
    status: IncidentStatus;
    reportedByUsername: string;
    reportedByFullName?: string | null;
    assignedToUsername: string | null;
    assignedToFullName?: string | null;
    detectedAt: string;
    ackDueAt: string;
    acknowledgedAt?: string;
    resolveDueAt: string;
    resolvedAt?: string;
    closedAt?: string;
    resolutionType?: ResolutionType;
    riskScore: number;
    riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    createdAt: string;
    updatedAt: string;
    iocs: IoCResponse[];
    tasks: TaskResponse[];
}

export interface IncidentFollowUp {
    id: number;
    incidentId: number;
    incidentCode: string;
    cycleNumber: number;
    description: string;
    ownerUsername: string;
    ownerEnabled: boolean;
    dueAt: string;
    completedAt?: string;
    completionNote?: string;
}

export interface PageResponse<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    size: number;
    number: number;
}
