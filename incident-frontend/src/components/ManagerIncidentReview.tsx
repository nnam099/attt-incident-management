import { useState } from 'react';
import type { ReactNode } from 'react';
import { Alert, Button, Card, Collapse, Form, Input, Modal, Tag } from 'antd';
import { format } from 'date-fns';
import type { IncidentResponse } from '../types';
import type { StatusChangeValues } from '../config/incidentWorkflow';
import { availableIncidentStatuses, resolutionLabels } from '../config/incidentWorkflow';
import { personName } from '../config/personName';
import IncidentHeading from './IncidentHeading';
import IncidentClosureFields from './IncidentClosureFields';

type ReviewAction = 'CLOSED' | 'INVESTIGATING' | 'REOPENED';

const actionLabels: Record<ReviewAction, string> = {
    CLOSED: 'Duyệt và đóng',
    INVESTIGATING: 'Yêu cầu điều tra lại',
    REOPENED: 'Mở lại sự cố',
};

type ReviewFields = Omit<StatusChangeValues, 'newStatus'>;

interface ManagerIncidentReviewProps {
    incident: IncidentResponse;
    backTo: string;
    resolutionNote?: string;
    auditWarning: boolean;
    attachments: ReactNode;
    history: ReactNode;
    coordination: ReactNode;
    onStatusChange: (values: StatusChangeValues) => Promise<boolean>;
}

function formatDate(value: string) {
    return format(new Date(value), 'HH:mm dd/MM/yyyy');
}

export default function ManagerIncidentReview({
    incident, backTo, resolutionNote, auditWarning, attachments, history, coordination, onStatusChange,
}: ManagerIncidentReviewProps) {
    const [action, setAction] = useState<ReviewAction | null>(null);
    const [submitting, setSubmitting] = useState(false);
    const options = availableIncidentStatuses(incident, true, false);
    const actions: ReviewAction[] = incident.status === 'RESOLVED'
        ? (['CLOSED', 'INVESTIGATING'] as const).filter(action => options.includes(action))
        : incident.status === 'CLOSED' ? ['REOPENED'] : [];
    const activeAction = action && actions.includes(action) ? action : null;
    const due = incident.resolveDueAt ? new Date(incident.resolveDueAt).getTime() : undefined;
    const completed = incident.resolvedAt ? new Date(incident.resolvedAt).getTime() : undefined;
    const late = due !== undefined && (completed ?? Date.now()) > due;
    const taskCount = incident.tasks.length;

    const submit = async (fields: ReviewFields) => {
        if (!activeAction || submitting) return;
        setSubmitting(true);
        try {
            if (await onStatusChange({ ...fields, newStatus: activeAction })) setAction(null);
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="manager-review">
            <IncidentHeading incident={incident} backTo={backTo} />
            {auditWarning && <Alert className="form-alert" type="error" showIcon
                message="Phát hiện sai lệch trong nhật ký xử lý." />}

            <div className={actions.length ? 'manager-review-grid' : undefined}>
                <Card size="small" title="Tóm tắt xử lý">
                    <dl className="manager-review-facts">
                        <div><dt>Người xử lý</dt><dd>{personName(incident.assignedToFullName, incident.assignedToUsername, 'Chưa phân công')}</dd></div>
                        <div><dt>Hệ thống ảnh hưởng</dt><dd>{incident.affectedSystem || 'Chưa ghi nhận'}</dd></div>
                        <div><dt>Lượt xử lý</dt><dd>{incident.cycleNumber}</dd></div>
                        <div><dt>SLA xử lý</dt><dd className="review-sla-status">{incident.status === 'CLOSED' && (!incident.resolvedAt || incident.resolutionType !== 'TRUE_POSITIVE')
                            ? 'Không áp dụng' : due === undefined ? 'Chưa có hạn' : <>
                            <Tag color={late ? 'error' : completed !== undefined ? 'success' : 'processing'}>
                                {late ? 'Trễ hạn' : completed !== undefined ? 'Đúng hạn' : 'Đang theo dõi'}
                            </Tag><span className="data-muted">Hạn {formatDate(incident.resolveDueAt)}</span>
                        </>}</dd></div>
                        {incident.resolvedAt && <div><dt>Giải quyết lúc</dt><dd>{formatDate(incident.resolvedAt)}</dd></div>}
                        {incident.closedAt && <div><dt>Đóng lúc</dt><dd>{formatDate(incident.closedAt)}</dd></div>}
                        {incident.resolutionType && <div><dt>Kết luận</dt><dd>{resolutionLabels[incident.resolutionType]}</dd></div>}
                    </dl>
                    {incident.resolvedAt && resolutionNote && <div className="manager-review-note">
                        <strong>Ghi chú khi giải quyết</strong>
                        <div className="incident-note">{resolutionNote}</div>
                    </div>}
                </Card>

                {actions.length > 0 && <Card className="review-action-card" size="small" title={incident.status === 'RESOLVED' ? 'Duyệt kết quả' : 'Sự cố đã đóng'}>
                    <div className="manager-review-actions">
                        {actions.map((next, index) => <Button key={next} type={index === 0 ? 'primary' : 'default'}
                            loading={submitting && action === next} onClick={() => setAction(next)}>{actionLabels[next]}</Button>)}
                    </div>
                </Card>}
            </div>

            <Collapse className="manager-review-more" items={[
                { key: 'history', label: 'Nhật ký xử lý', children: history },
                { key: 'evidence', label: 'Hồ sơ xử lý', children: (
                    <div className="manager-review-expanded">
                        <Card size="small" title="Báo cáo ban đầu">
                            <p className="data-muted">{personName(incident.reportedByFullName, incident.reportedByUsername)} · {formatDate(incident.createdAt)}{incident.categoryName && ` · ${incident.categoryName}`}</p>
                            <div className="incident-description">{incident.description}</div>
                        </Card>
                        {attachments}
                        {incident.iocs.length > 0 && <Card size="small" title="Chỉ dấu xâm nhập">
                            <ul className="manager-review-list">
                                {incident.iocs.map(ioc => <li key={ioc.id}>
                                    <Tag>{ioc.type}</Tag><strong>{ioc.value}</strong>
                                    {ioc.description && <div className="data-muted">{ioc.description}</div>}
                                </li>)}
                            </ul>
                        </Card>}
                        {taskCount > 0 && <Card size="small" title={`Checklist · ${incident.tasks.filter(task => task.isCompleted || task.waiverReason).length}/${taskCount} đã xử lý`}>
                            <ul className="manager-review-list">
                                {incident.tasks.map(task => <li key={task.id}>
                                    {task.taskName}<div className="data-muted">{task.waiverReason
                                        ? `Không áp dụng · ${task.waiverReason}` : task.isCompleted ? 'Đã hoàn thành' : 'Chưa hoàn thành'}</div>
                                </li>)}
                            </ul>
                        </Card>}
                    </div>
                ) },
                { key: 'coordination', label: 'Điều phối', children: <div className="manager-review-expanded">{coordination}</div> },
            ]} />

            <Modal className="soc-dialog" open={Boolean(activeAction)} title={activeAction ? actionLabels[activeAction] : undefined}
                onCancel={() => setAction(null)} closable={!submitting} mask={{ closable: !submitting }}
                keyboard={!submitting} footer={null} destroyOnHidden>
                {activeAction && <Form<ReviewFields> key={activeAction} layout="vertical" onFinish={submit}>
                    {activeAction === 'CLOSED' && <IncidentClosureFields incident={incident} />}
                    <Form.Item name="note" label="Lý do hoặc tóm tắt xử lý"
                        rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập nội dung' }]}>
                        <Input.TextArea rows={3} maxLength={2000} />
                    </Form.Item>
                    <div className="form-actions">
                        <Button disabled={submitting} onClick={() => setAction(null)}>Hủy</Button>
                        <Button type="primary" htmlType="submit" loading={submitting}>{actionLabels[activeAction]}</Button>
                    </div>
                </Form>}
            </Modal>
        </div>
    );
}
