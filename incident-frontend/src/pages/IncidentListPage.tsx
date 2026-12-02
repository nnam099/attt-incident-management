import React, { useCallback, useEffect, useRef, useState } from 'react';
import { App, Table, Button, Dropdown, Empty, Pagination, Select, Spin, Switch, Input } from 'antd';
import { ArrowRightOutlined, DownloadOutlined, FileExcelOutlined, FilePdfOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import type { TableColumnsType } from 'antd';
import { format } from 'date-fns';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import api, { BACKEND_BASE_URL, getAccessToken, refreshSession } from '../services/api';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { IncidentResponse, PageResponse } from '../types';
import { useAuth } from '../context/auth';
import { getIncidentListScope, getPrimaryRole } from '../config/roleExperience';
import type { AppRole } from '../config/roleExperience';
import { personName } from '../config/personName';
import { severityLabels, statusLabels } from '../config/incidentLabels';
import IncidentTag from '../components/IncidentTag';
import PageHeading from '../components/PageHeading';

const { Search } = Input;
const PAGE_SIZE = 10;
const statusOptions = Object.entries(statusLabels).map(([value, label]) => ({ value, label }));
const severityOptions = Object.entries(severityLabels).map(([value, label]) => ({ value, label }));

const visibleColumns: Record<AppRole, string[]> = {
    ADMIN: ['incident', 'status', 'reportedByUsername', 'assignedToUsername'],
    MANAGER: ['incident', 'severity', 'status', 'assignedToUsername', 'resolveDueAt'],
    HELPDESK: ['incident', 'reportedByUsername', 'severity', 'ackDueAt', 'assignedToUsername'],
    ANALYST: ['incident', 'status', 'severity', 'resolveDueAt'],
    REPORTER: ['incident', 'status', 'createdAt'],
};

function IncidentDeadline({ value, pending }: { value: string; pending: boolean }) {
    if (!value) return null;
    const date = new Date(value);
    const overdue = pending && date < new Date();
    return <time dateTime={value} className={overdue ? 'data-time data-overdue' : 'data-time'}>
        {format(date, 'HH:mm - dd/MM')}{overdue && ' (Trễ)'}
    </time>;
}

function IncidentReportedTime({ value }: { value: string }) {
    return <time dateTime={value} className="data-time">{format(new Date(value), 'dd/MM/yyyy HH:mm')}</time>;
}

function IncidentCardFields({ incident, role }: { incident: IncidentResponse; role: AppRole }) {
    const fields = visibleColumns[role];
    return <dl className="incident-mobile-fields">
        {fields.includes('reportedByUsername') && <div>
            <dt>Người báo cáo</dt><dd>{personName(incident.reportedByFullName, incident.reportedByUsername)}</dd>
        </div>}
        {fields.includes('assignedToUsername') && <div>
            <dt>Người xử lý</dt><dd>{personName(incident.assignedToFullName, incident.assignedToUsername, 'Chưa phân công')}</dd>
        </div>}
        {fields.includes('ackDueAt') && incident.ackDueAt && <div>
            <dt>Hạn tiếp nhận</dt><dd><IncidentDeadline value={incident.ackDueAt} pending={!incident.acknowledgedAt} /></dd>
        </div>}
        {fields.includes('resolveDueAt') && incident.resolveDueAt && <div>
            <dt>Hạn xử lý</dt><dd><IncidentDeadline value={incident.resolveDueAt} pending={incident.status !== 'RESOLVED' && incident.status !== 'CLOSED'} /></dd>
        </div>}
        {fields.includes('createdAt') && <div>
            <dt>Ngày báo cáo</dt><dd><IncidentReportedTime value={incident.createdAt} /></dd>
        </div>}
    </dl>;
}

const IncidentListPage: React.FC = () => {
    const { message } = App.useApp();
    const [data, setData] = useState<IncidentResponse[]>([]);
    const [loading, setLoading] = useState(false);
    const [pagination, setPagination] = useState({ query: '', current: 1, total: 0 });
    const [loadError, setLoadError] = useState(false);
    const requestSequence = useRef(0);
    const refreshCurrentView = useRef<() => void>(() => {});

    // Filters
    const [severityFilter, setSeverityFilter] = useState<string | undefined>(undefined);

    const navigate = useNavigate();
    const [searchParams, setSearchParams] = useSearchParams();
    const searchText = searchParams.get('q') ?? '';
    const handover = searchParams.get('handover') === 'true';
    const showOnlyOverdue = searchParams.get('overdue') === 'true';
    const [searchInput, setSearchInput] = useState(searchText);
    const { user } = useAuth();
    const role = getPrimaryRole(user?.roles);
    const { status: statusFilter, mine: mineFilter } = getIncidentListScope(role, searchParams);
    const canExport = role === 'ADMIN' || role === 'MANAGER';
    const isApprovalQueue = role === 'MANAGER' && statusFilter === 'RESOLVED';
    const viewTitle: Record<AppRole, string> = {
        ADMIN: 'Giám sát sự cố',
        MANAGER: isApprovalQueue ? 'Chờ phê duyệt' : 'Tất cả sự cố',
        HELPDESK: statusFilter === 'TRIAGE' ? 'Đang phân loại' : 'Chờ tiếp nhận',
        ANALYST: 'Ca được giao',
        REPORTER: 'Sự cố của tôi',
    };
    const listPath = `/incidents${searchParams.size ? `?${searchParams}` : ''}`;
    const isIntakeQueue = role === 'HELPDESK' && statusFilter === 'NEW';
    const sort = isIntakeQueue ? 'ackDueAt,asc' : isApprovalQueue ? 'resolvedAt,asc' : 'createdAt,desc';
    const filters = new URLSearchParams({ size: String(PAGE_SIZE), sort });
    if (statusFilter) filters.set('status', statusFilter);
    if (mineFilter) filters.set('mine', mineFilter);
    if (handover && canExport) filters.set('handover', 'true');
    if (searchText.trim()) filters.set('q', searchText.trim());
    if (role === 'MANAGER' && severityFilter) filters.set('severity', severityFilter);
    if (canExport && showOnlyOverdue) filters.set('overdue', 'true');
    const query = filters.toString();
    const matchesQuery = pagination.query === query;
    const current = matchesQuery ? pagination.current : 1;

    const changeStatusFilter = (status?: string) => {
        setSearchParams(previous => {
            const next = new URLSearchParams(previous);
            if (status) next.set('status', status); else next.delete('status');
            return next;
        });
    };

    const submitSearch = (value: string) => {
        setSearchParams(previous => {
            const next = new URLSearchParams(previous);
            const query = value.trim();
            if (query) next.set('q', query); else next.delete('q');
            return next;
        });
    };

    useEffect(() => {
        setSearchInput(searchText);
    }, [searchText]);

    const fetchIncidents = useCallback(async (page: number) => {
        const requestId = ++requestSequence.current;
        setLoading(true);
        setLoadError(false);
        try {
            const res = await api.get<PageResponse<IncidentResponse>>(`/incidents?${query}&page=${page - 1}`);
            if (requestId !== requestSequence.current) return;
            const lastPage = Math.max(1, res.data.totalPages);
            setData(res.data.content);
            setPagination({
                query,
                current: Math.min(page, lastPage),
                total: res.data.totalElements,
            });
        } catch {
            if (requestId === requestSequence.current) setLoadError(true);
        } finally {
            if (requestId === requestSequence.current) setLoading(false);
        }
    }, [query]);

    refreshCurrentView.current = () => void fetchIncidents(current);

    useEffect(() => {
        const sequence = requestSequence;
        void fetchIncidents(current);
        return () => { sequence.current++; };
    }, [current, fetchIncidents]);

    useEffect(() => {
        let refreshTimer: ReturnType<typeof setTimeout> | undefined;
        const scheduleRefresh = () => {
            if (refreshTimer) clearTimeout(refreshTimer);
            refreshTimer = setTimeout(() => refreshCurrentView.current(), 200);
        };
        const client = new Client({
            webSocketFactory: () => new SockJS(`${BACKEND_BASE_URL}/ws`),
            beforeConnect: async () => {
                let token = getAccessToken();
                try {
                    token = (await refreshSession()).token;
                } catch {
                    // A still-valid access token can be used during a refresh outage.
                }
                client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
            },
            onConnect: () => {
                const destination = role === 'ANALYST' || role === 'REPORTER'
                    ? '/user/queue/incidents' : '/topic/incidents';
                client.subscribe(destination, scheduleRefresh);
                scheduleRefresh(); // Catch changes made while the connection was unavailable.
            },
            reconnectDelay: 5000,
        });
        client.activate();
        return () => {
            if (refreshTimer) clearTimeout(refreshTimer);
            void client.deactivate();
        };
    }, [role]);

    const handleExport = async (type: 'excel' | 'pdf') => {
        try {
            message.loading({ content: 'Đang trích xuất dữ liệu...', key: 'export' });
            const res = await api.get(`/reports/export/${type}`, { responseType: 'blob' });
            const url = window.URL.createObjectURL(new Blob([res.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', `incidents_report.${type === 'excel' ? 'xlsx' : 'pdf'}`);
            document.body.appendChild(link);
            link.click();
            link.parentNode?.removeChild(link);
            window.URL.revokeObjectURL(url);
            message.success({ content: 'Trích xuất thành công!', key: 'export', duration: 2 });
        } catch {
            message.error({ content: 'Lỗi khi trích xuất dữ liệu', key: 'export', duration: 2 });
        }
    };

    const columns: TableColumnsType<IncidentResponse> = [
        {
            title: 'Sự cố', key: 'incident',
            render: (_, incident) => <div className="incident-list-title">
                <Link to={`/incidents/${incident.id}`} state={{ incidentListPath: listPath }}>{incident.title}</Link>
                <div className="incident-meta">
                    <span className="incident-code">{incident.incidentCode}</span>
                    {incident.needsHandover && <span className="incident-attention">Cần bàn giao</span>}
                    {incident.escalatedAt && !incident.escalationAcknowledgedAt &&
                        <span className="incident-attention">Chờ xác nhận leo thang</span>}
                </div>
            </div>,
        },
        {
            title: 'Mức độ',
            dataIndex: 'severity',
            key: 'severity',
            render: (severity: IncidentResponse['severity']) => <IncidentTag severity={severity} />,
        },
        {
            title: 'Trạng thái',
            dataIndex: 'status',
            key: 'status',
            render: (status: IncidentResponse['status']) => <IncidentTag status={status} />,
        },
        {
            title: 'Người báo cáo',
            dataIndex: 'reportedByUsername',
            key: 'reportedByUsername',
            render: (username: string, incident) => personName(incident.reportedByFullName, username),
        },
        {
            title: 'Người xử lý',
            dataIndex: 'assignedToUsername',
            key: 'assignedToUsername',
            render: (username: string | null, incident) => personName(incident.assignedToFullName, username, 'Chưa phân công'),
        },
        {
            title: 'Hạn tiếp nhận',
            dataIndex: 'ackDueAt',
            key: 'ackDueAt',
            render: (value: string, record) => <IncidentDeadline value={value} pending={!record.acknowledgedAt} />,
        },
        {
            title: 'Hạn xử lý',
            dataIndex: 'resolveDueAt',
            key: 'resolveDueAt',
            render: (value: string, record) => <IncidentDeadline value={value} pending={record.status !== 'RESOLVED' && record.status !== 'CLOSED'} />,
        },
        {
            title: 'Ngày báo cáo',
            dataIndex: 'createdAt',
            key: 'createdAt',
            render: (value: string) => <IncidentReportedTime value={value} />,
        },
    ];

    const orderedColumns = visibleColumns[role].flatMap(key => columns.filter(column => column.key === key));
    const emptyMessage = loadError ? 'Không có dữ liệu để hiển thị' : searchText || role === 'MANAGER' || role === 'ADMIN'
        ? 'Không tìm thấy sự cố' : role === 'REPORTER' ? 'Bạn chưa khai báo sự cố nào'
            : role === 'ANALYST' ? 'Chưa có ca được giao' : 'Hàng chờ đang trống';
    const loadingResults = loading || (!matchesQuery && !loadError);
    const visibleIncidents = matchesQuery ? data : [];
    const total = matchesQuery ? pagination.total : 0;
    const goToPage = (page: number) => setPagination(previous => ({ ...previous, current: page }));

    return (
        <div>
            <PageHeading title={handover ? 'Ca cần bàn giao' : mineFilter === 'ESCALATED' ? 'Ca leo thang'
                : mineFilter === 'SERVICE_OWNER' ? 'Ca cần phối hợp' : viewTitle[role]} actions={(canExport || role === 'REPORTER') && <>
                    {canExport && <Dropdown trigger={['click']} menu={{ items: [
                        { key: 'excel', icon: <FileExcelOutlined />, label: 'Xuất Excel', onClick: () => void handleExport('excel') },
                        { key: 'pdf', icon: <FilePdfOutlined />, label: 'Xuất PDF', onClick: () => void handleExport('pdf') },
                    ] }}>
                        <Button icon={<DownloadOutlined aria-hidden="true" />}>Xuất báo cáo</Button>
                    </Dropdown>}
                    {role === 'REPORTER' && <Button type="primary" icon={<PlusOutlined />}
                        onClick={() => navigate('/incidents/new')}>Khai báo sự cố</Button>}
                </>} />

            <div className="data-toolbar incident-list-toolbar">
                <Search className="toolbar-search" aria-label="Tìm sự cố" placeholder="Mã hoặc tiêu đề" allowClear
                    value={searchInput} onChange={event => setSearchInput(event.target.value)} onSearch={submitSearch} />
                {role !== 'REPORTER' && role !== 'HELPDESK' && <Select
                    aria-label="Lọc theo trạng thái"
                    placeholder="Trạng thái"
                    allowClear
                    value={statusFilter}
                    onChange={changeStatusFilter}
                    options={statusOptions}
                />}
                {role === 'MANAGER' && <>
                    <Select
                        aria-label="Lọc theo mức độ"
                        placeholder="Mức độ"
                        allowClear
                        value={severityFilter}
                        onChange={setSeverityFilter}
                        options={severityOptions}
                    />
                    <label className="toolbar-field">
                        <Switch size="small" aria-label="Chỉ hiện ca trễ SLA" checked={showOnlyOverdue}
                            onChange={checked => setSearchParams(previous => {
                                const next = new URLSearchParams(previous);
                                if (checked) next.set('overdue', 'true'); else next.delete('overdue');
                                return next;
                            })} />
                        <span>Trễ SLA</span>
                    </label>
                </>}
            </div>

            {loadError && <div className="list-error" role="alert">
                Không thể tải danh sách sự cố.
                <Button type="link" icon={<ReloadOutlined />} loading={loading} onClick={() => refreshCurrentView.current()}>Thử lại</Button>
            </div>}

            <section className="data-panel incident-results" aria-labelledby="incident-results-heading">
                <div className="data-panel-heading">
                    <h2 id="incident-results-heading">Danh sách hồ sơ</h2>
                    {matchesQuery && <span className="data-muted" aria-live="polite">{total.toLocaleString('vi-VN')} hồ sơ</span>}
                </div>
                <div className="incident-desktop-table"><Table
                    size="small"
                    columns={orderedColumns}
                    dataSource={visibleIncidents}
                    rowKey="id"
                    loading={loadingResults}
                    scroll={{ x: role === 'REPORTER' ? 480 : 685 }}
                    locale={{ emptyText: emptyMessage }}
                    pagination={{
                        current,
                        pageSize: PAGE_SIZE,
                        total,
                        hideOnSinglePage: true,
                        showSizeChanger: false,
                        onChange: goToPage,
                    }}
                /></div>
                <div className="incident-mobile-list">
                    <Spin spinning={loadingResults}>
                        {visibleIncidents.length ? <ul>
                            {visibleIncidents.map(incident => <li key={incident.id}>
                                <Link to={`/incidents/${incident.id}`} state={{ incidentListPath: listPath }}
                                    className="incident-mobile-card" data-severity={incident.severity}>
                                    <div className="incident-mobile-identifiers">
                                        <span className="incident-code">{incident.incidentCode}</span>
                                        <ArrowRightOutlined aria-hidden="true" />
                                    </div>
                                    <strong>{incident.title}</strong>
                                    <div className="incident-mobile-tags">
                                        <IncidentTag status={incident.status} />
                                        {visibleColumns[role].includes('severity') && <IncidentTag severity={incident.severity} />}
                                    </div>
                                    <IncidentCardFields incident={incident} role={role} />
                                    {incident.needsHandover && <span className="incident-attention">Cần bàn giao</span>}
                                    {incident.escalatedAt && !incident.escalationAcknowledgedAt &&
                                        <span className="incident-attention">Chờ xác nhận leo thang</span>}
                                </Link>
                            </li>)}
                        </ul> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={emptyMessage} />}
                        <Pagination current={current} total={total} pageSize={PAGE_SIZE} onChange={goToPage}
                            simple hideOnSinglePage showSizeChanger={false} />
                    </Spin>
                </div>
            </section>
        </div>
    );
};

export default IncidentListPage;
