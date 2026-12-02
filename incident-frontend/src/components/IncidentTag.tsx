import { Tag } from 'antd';
import type { IncidentSeverity, IncidentStatus } from '../types';
import { severityLabels, statusLabels } from '../config/incidentLabels';

const severityColors: Record<IncidentSeverity, string> = {
    CRITICAL: 'magenta',
    HIGH: 'volcano',
    MEDIUM: 'blue',
    LOW: 'cyan',
};

const statusColors: Record<IncidentStatus, string> = {
    NEW: 'cyan',
    TRIAGE: 'geekblue',
    INVESTIGATING: 'blue',
    CONTAINED: 'orange',
    RECOVERED: 'lime',
    RESOLVED: 'green',
    CLOSED: 'default',
    REOPENED: 'red',
};

export default function IncidentTag(props: { status: IncidentStatus } | { severity: IncidentSeverity; score?: number }) {
    if ('status' in props) return <Tag className="incident-chip" color={statusColors[props.status]} title={props.status}>
        <span className="incident-chip-dot" aria-hidden="true" />{statusLabels[props.status]}
    </Tag>;

    return <Tag className="incident-chip" color={severityColors[props.severity]} title={props.severity}>
        <span className="incident-chip-dot" aria-hidden="true" />
        {props.score != null && `${props.score}/100 · `}{severityLabels[props.severity]}
    </Tag>;
}
