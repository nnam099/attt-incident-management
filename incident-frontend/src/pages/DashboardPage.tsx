import { useCallback, useEffect, useRef, useState } from 'react';
import { Button, Segmented, Spin } from 'antd';
import { ArrowRightOutlined, AuditOutlined, ClockCircleOutlined, FolderOpenOutlined,
    ReloadOutlined, SwapOutlined, WarningOutlined } from '@ant-design/icons';
import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import api, { BACKEND_BASE_URL, getAccessToken, refreshSession } from '../services/api';
import type { IncidentResponse, PageResponse } from '../types';
import { personName } from '../config/personName';
import IncidentTag from '../components/IncidentTag';
import PageHeading from '../components/PageHeading';
import IncidentActivityChart from '../components/IncidentActivityChart';
import { periodOptions } from '../config/socActivity';
import type { TimeFrame } from '../config/socActivity';

interface SlaSummary {
    ackOnTimeCount: number;
    ackPendingCount: number;
    ackOverdueCount: number;
    resolveOnTimeCount: number;
    resolvePendingCount: number;
    resolveOverdueCount: number;
    averageMttaHours: number;
    averageMttrHours: number;
    slaComplianceRate: number;
    totalOpenIncidents: number;
    overdueOpenIncidents: number;
    handoverIncidents: number;
    receivedInPeriodCount: number;
    acknowledgedInPeriodSampleCount: number;
    technicalCompletionsInPeriodCount: number;
    resolutionSlaSampleCount: number;
    overdueFollowUpCount: number;
    incidentsByDate: Record<string, number>;
}

const approvalPath = '/incidents?status=RESOLVED';
const numberFormat = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 });
const syncTime = new Intl.DateTimeFormat('vi-VN', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });

function DashboardMetric({ label, value, icon, tone, to }: {
    label: string; value?: number; icon: ReactNode; tone: string; to?: string;
}) {
    const content = <>
        <span className="dashboard-metric-top">
            <span className="dashboard-metric-icon" aria-hidden="true">{icon}</span>
            {to && <ArrowRightOutlined className="dashboard-metric-link" aria-hidden="true" />}
        </span>
        <span className="dashboard-metric-value">{value == null ? '—' : numberFormat.format(value)}</span>
        <span className="dashboard-metric-label">{label}</span>
    </>;
    return to
        ? <Link className="dashboard-metric" data-tone={tone} to={to}>{content}</Link>
        : <div className="dashboard-metric" data-tone={tone}>{content}</div>;
}

function SlaBreakdown({ label, onTime, pending, overdue }: {
    label: string; onTime: number; pending: number; overdue: number;
}) {
    const states = [
        { key: 'on-time', label: 'Đúng hạn', count: onTime },
        { key: 'pending', label: 'Chưa đến hạn', count: pending },
        { key: 'overdue', label: 'Trễ hạn', count: overdue },
    ];
    const total = onTime + pending + overdue;
    return <div className="sla-breakdown-row">
        <h3>{label}</h3>
        <div className="sla-track" aria-hidden="true">
            {total > 0 && states.filter(state => state.count > 0).map(state => (
                <span key={state.key} data-state={state.key} style={{ flexGrow: state.count }} />
            ))}
        </div>
        <dl className="sla-legend">
            {states.map(state => <div key={state.key} data-state={state.key}>
                <dt>{state.label}</dt><dd>{numberFormat.format(state.count)}</dd>
            </div>)}
        </dl>
    </div>;
}

export default function DashboardPage() {
    const [queue, setQueue] = useState<PageResponse<IncidentResponse> | null>(null);
    const [sla, setSla] = useState<SlaSummary | null>(null);
    const [loading, setLoading] = useState(true);
    const [timeFrame, setTimeFrame] = useState<TimeFrame>('month');
    const [displayedPeriod, setDisplayedPeriod] = useState<TimeFrame>('month');
    const [updatedAt, setUpdatedAt] = useState<Date | null>(null);
    const requestSequence = useRef(0);

    const refresh = useCallback(async () => {
        const id = ++requestSequence.current;
        setLoading(true);
        const [queueResult, slaResult] = await Promise.allSettled([
            api.get<PageResponse<IncidentResponse>>('/incidents', {
                params: { status: 'RESOLVED', size: 5, sort: 'resolvedAt,asc' },
            }),
            api.get<SlaSummary>('/reports/dashboard', { params: { timeFrame } }),
        ]);
        if (id !== requestSequence.current) return;
        setQueue(queueResult.status === 'fulfilled' ? queueResult.value.data : null);
        setSla(slaResult.status === 'fulfilled' ? slaResult.value.data : null);
        setDisplayedPeriod(timeFrame);
        if (slaResult.status === 'fulfilled') setUpdatedAt(new Date());
        setLoading(false);
    }, [timeFrame]);

    useEffect(() => {
        const sequence = requestSequence;
        void refresh();
        const client = new Client({
            webSocketFactory: () => new SockJS(`${BACKEND_BASE_URL}/ws`),
            beforeConnect: async () => {
                const session = await refreshSession().catch(() => null);
                const token = session?.token ?? getAccessToken();
                client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
            },
            onConnect: () => client.subscribe('/topic/incidents', () => void refresh()),
            reconnectDelay: 5000,
        });
        client.activate();
        return () => {
            sequence.current++;
            void client.deactivate();
        };
    }, [refresh]);

    return (
        <>
            <PageHeading title="Tổng quan SOC" actions={<>
                {updatedAt && <span className="data-muted dashboard-sync"><ClockCircleOutlined aria-hidden="true" />
                    Cập nhật {syncTime.format(updatedAt)}</span>}
                <Button icon={<ReloadOutlined aria-hidden />} loading={loading} onClick={() => void refresh()}>Làm mới</Button>
            </>} />

            <section className="dashboard-metrics" aria-label="Ca tồn hiện tại">
                <DashboardMetric label="Ca chưa đóng" value={sla?.totalOpenIncidents}
                    icon={<FolderOpenOutlined />} tone="cyan" />
                <DashboardMetric label="Ca đang quá hạn" value={sla?.overdueOpenIncidents}
                    icon={<WarningOutlined />} tone="red" to="/incidents?overdue=true" />
                <DashboardMetric label="Ca cần bàn giao" value={sla?.handoverIncidents}
                    icon={<SwapOutlined />} tone="violet" to="/incidents?handover=true" />
                <DashboardMetric label="Hậu kiểm quá hạn" value={sla?.overdueFollowUpCount}
                    icon={<AuditOutlined />} tone="amber" to="/follow-ups?view=queue" />
            </section>

            <div className="manager-dashboard">
                <section className="data-panel dashboard-activity" aria-labelledby="activity-heading" aria-busy={loading}>
                    <div className="data-panel-heading">
                        <div>
                            <h2 id="activity-heading">Xu hướng khai báo</h2>
                            {sla && <div className="dashboard-chart-total">
                                <strong>{numberFormat.format(sla.receivedInPeriodCount)}</strong> hồ sơ trong kỳ
                            </div>}
                        </div>
                        <Segmented options={periodOptions} value={timeFrame} onChange={setTimeFrame}
                            aria-label="Kỳ thống kê" size="small" />
                    </div>
                    {sla && updatedAt ? <IncidentActivityChart counts={sla.incidentsByDate ?? {}}
                        period={displayedPeriod} updatedAt={updatedAt} /> : (
                        <div className="workspace-panel-message dashboard-chart-empty">
                            {loading ? <Spin size="small" aria-label="Đang tải biểu đồ" /> : <span role="alert">Không thể tải biểu đồ.</span>}
                        </div>
                    )}
                </section>

                <section className="data-panel dashboard-approvals" aria-labelledby="approval-heading">
                    <div className="data-panel-heading">
                        <h2 id="approval-heading">Chờ phê duyệt {queue && <span className="dashboard-count">{queue.totalElements}</span>}</h2>
                        {queue && queue.totalElements > 0 && <Link to={approvalPath}>Xem tất cả <ArrowRightOutlined aria-hidden="true" /></Link>}
                    </div>
                    {queue && queue.content.length > 0 ? <ul className="approval-list">
                        {queue.content.map(incident => <li key={incident.id}>
                            <div className="incident-list-title">
                                <Link to={`/incidents/${incident.id}`} state={{ incidentListPath: '/dashboard' }}>
                                    {incident.title}
                                </Link>
                                <div className="incident-meta">
                                    <span className="incident-code">{incident.incidentCode}</span>
                                    <span className="data-muted">{personName(incident.assignedToFullName, incident.assignedToUsername, 'Chưa phân công')}</span>
                                </div>
                            </div>
                            <IncidentTag severity={incident.severity} />
                        </li>)}
                    </ul> : <div className="workspace-panel-message">
                        {loading ? <Spin size="small" aria-label="Đang tải hàng chờ" />
                            : queue ? 'Không có sự cố chờ duyệt.' : <span role="alert">Không thể tải hàng chờ.</span>}
                    </div>}
                </section>

                <section className="data-panel dashboard-sla" aria-labelledby="sla-heading" aria-busy={loading}>
                    <div className="data-panel-heading">
                        <h2 id="sla-heading">Hiệu suất SLA</h2>
                        <span className="data-muted">{periodOptions.find(option => option.value === displayedPeriod)?.label} gần nhất</span>
                    </div>
                    {sla ? <div className="dashboard-sla-grid">
                        <div className="sla-breakdown">
                            <div className="data-muted">Ca khai báo trong kỳ</div>
                            <SlaBreakdown label="Tiếp nhận" onTime={sla.ackOnTimeCount} pending={sla.ackPendingCount} overdue={sla.ackOverdueCount} />
                            <SlaBreakdown label="Xử lý" onTime={sla.resolveOnTimeCount} pending={sla.resolvePendingCount} overdue={sla.resolveOverdueCount} />
                        </div>
                        <dl className="sla-kpis">
                            <div><dt>MTTA theo ngày khai báo</dt><dd>{sla.acknowledgedInPeriodSampleCount ? `${numberFormat.format(sla.averageMttaHours)} giờ` : '—'}</dd>
                                <dd className="data-muted">{sla.acknowledgedInPeriodSampleCount ? `${sla.acknowledgedInPeriodSampleCount} hồ sơ` : 'Chưa có mẫu'}</dd></div>
                            <div><dt>MTTR theo ngày hoàn tất</dt><dd>{sla.technicalCompletionsInPeriodCount ? `${numberFormat.format(sla.averageMttrHours)} giờ` : '—'}</dd>
                                <dd className="data-muted">{sla.technicalCompletionsInPeriodCount ? `${sla.technicalCompletionsInPeriodCount} lượt` : 'Chưa có mẫu'}</dd></div>
                            <div><dt>Lượt hoàn tất đúng SLA</dt><dd>{sla.resolutionSlaSampleCount ? `${numberFormat.format(sla.slaComplianceRate)}%` : '—'}</dd>
                                <dd className="data-muted">{sla.resolutionSlaSampleCount ? `${sla.resolutionSlaSampleCount} lượt có hạn` : 'Chưa có mẫu'}</dd></div>
                        </dl>
                    </div> : <div className="workspace-panel-message">
                        {loading ? <Spin size="small" aria-label="Đang tải tiến độ SLA" />
                            : <span role="alert">Không thể tải tiến độ SLA.</span>}
                    </div>}
                </section>
            </div>
        </>
    );
}
