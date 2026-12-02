import type { ReactNode } from 'react';
import type { IncidentResponse } from '../types';
import IncidentTag from './IncidentTag';
import PageHeading from './PageHeading';

export default function IncidentHeading({ incident, backTo, compact = false, extras }: {
    incident: IncidentResponse;
    backTo: string;
    compact?: boolean;
    extras?: ReactNode;
}) {
    return <div className="case-banner" data-severity={incident.severity}>
        <PageHeading title={incident.title} identifier={incident.incidentCode} backTo={backTo}
            actions={<div className="case-banner-badges">
                <IncidentTag status={incident.status} />
                <IncidentTag severity={incident.severity} />
            </div>} />
        {(!compact || extras) && <div className="case-banner-meta">
            {!compact && incident.categoryName && <span>{incident.categoryName}</span>}
            {!compact && <span>Lượt xử lý {incident.cycleNumber}</span>}
            {extras}
        </div>}
    </div>;
}
