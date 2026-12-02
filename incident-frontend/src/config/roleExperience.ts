export type AppRole = 'ADMIN' | 'MANAGER' | 'HELPDESK' | 'ANALYST' | 'REPORTER';

const rolePriority: AppRole[] = ['ADMIN', 'MANAGER', 'HELPDESK', 'ANALYST', 'REPORTER'];

export const getPrimaryRole = (roles: string[] = []): AppRole =>
    rolePriority.find(role => roles.includes(`ROLE_${role}`)) ?? 'REPORTER';

export const roleExperience: Record<AppRole, {
    label: string;
    homePath: string;
    incidentPath: string;
}> = {
    ADMIN: {
        label: 'Quản trị hệ thống',
        homePath: '/users',
        incidentPath: '/incidents',
    },
    MANAGER: {
        label: 'Quản lý SOC',
        homePath: '/dashboard',
        incidentPath: '/incidents',
    },
    HELPDESK: {
        label: 'Tiếp nhận sự cố',
        homePath: '/incidents?status=NEW',
        incidentPath: '/incidents?status=NEW',
    },
    ANALYST: {
        label: 'Chuyên viên SOC',
        homePath: '/incidents?mine=ASSIGNED',
        incidentPath: '/incidents?mine=ASSIGNED',
    },
    REPORTER: {
        label: 'Người báo cáo',
        homePath: '/incidents?mine=REPORTED',
        incidentPath: '/incidents?mine=REPORTED',
    },
};

export const getHomePath = (roles: string[] = []) =>
    roleExperience[getPrimaryRole(roles)].homePath;

export const getIncidentListScope = (role: AppRole, params: URLSearchParams) => {
    const mine = params.get('mine');
    if (mine === 'ESCALATED' || mine === 'SERVICE_OWNER') return { mine };
    const status = params.get('status') || undefined;
    switch (role) {
        case 'HELPDESK': return { status: status === 'TRIAGE' ? 'TRIAGE' : 'NEW' };
        case 'ANALYST': return { status, mine: 'ASSIGNED' };
        case 'REPORTER': return { mine: 'REPORTED' };
        default: return { status };
    }
};
