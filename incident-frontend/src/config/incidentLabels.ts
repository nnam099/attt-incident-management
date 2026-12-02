import type { IncidentSeverity, IncidentStatus } from '../types';

export const severityLabels: Record<IncidentSeverity, string> = {
    CRITICAL: 'Nghiêm trọng',
    HIGH: 'Cao',
    MEDIUM: 'Trung bình',
    LOW: 'Thấp',
};

export const statusLabels: Record<IncidentStatus, string> = {
    NEW: 'Mới tạo',
    TRIAGE: 'Đang phân loại',
    INVESTIGATING: 'Đang điều tra',
    CONTAINED: 'Đã cô lập',
    RECOVERED: 'Đã khôi phục',
    RESOLVED: 'Chờ duyệt',
    CLOSED: 'Đã đóng',
    REOPENED: 'Mở lại',
};
