import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useLocation, useParams, useNavigate } from 'react-router-dom';
import { App, Card, Descriptions, Tag, Button, Typography, Select, Form, Input, Upload, Table, Progress, Alert, Row, Col, Modal, Spin, Popconfirm, Space } from 'antd';
import { SaveOutlined, SendOutlined, DownloadOutlined, UploadOutlined, EditOutlined } from '@ant-design/icons';
import { format } from 'date-fns';
import { isAxiosError } from 'axios';
import api, { BACKEND_BASE_URL, getAccessToken, refreshSession } from '../services/api';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { IncidentFollowUp, IncidentResponse } from '../types';
import { useAuth } from '../context/auth';
import { getPrimaryRole, roleExperience } from '../config/roleExperience';
import { availableIncidentStatuses, requiresStatusNote, resolutionLabels } from '../config/incidentWorkflow';
import type { StatusChangeValues } from '../config/incidentWorkflow';
import { personName } from '../config/personName';
import AttachmentPreview from '../components/AttachmentPreview';
import IncidentTag from '../components/IncidentTag';
import ManagerIncidentReview from '../components/ManagerIncidentReview';
import IncidentHeading from '../components/IncidentHeading';
import IncidentClosureFields from '../components/IncidentClosureFields';
import IncidentTriageForm from '../components/IncidentTriageForm';
import IncidentOperationsPanel from '../components/IncidentOperationsPanel';
import ActionNoteButton from '../components/ActionNoteButton';
import EvidenceButton from '../components/EvidenceButton';
import FollowUpList from '../components/FollowUpList';

const { Text } = Typography;
const { Option } = Select;
const { TextArea } = Input;

interface LogResponse {
    id: number;
    actionType: string;
    oldValue: string;
    newValue: string;
    oldValueFullName?: string | null;
    newValueFullName?: string | null;
    note: string;
    actor: string;
    actorFullName?: string | null;
    timestamp: string;
}

interface AttachmentResponse {
    id: number;
    fileName: string;
    contentType: string | null;
    fileSize: number;
    uploadedBy: string | null;
    uploadedByFullName?: string | null;
    uploadedAt: string;
    canRemove: boolean;
    sha256?: string;
    evidenceSource?: string;
    collectedAt?: string;
}

interface AssigneeResponse {
    id: number;
    username: string;
    fullName?: string;
}

interface AuditIntegrityResponse {
    valid: boolean;
    checkedRecords: number;
    firstInvalidLogId?: number;
}

const STATUS_LABELS: Record<string, string> = {
    NEW: 'Mới tạo (NEW)',
    TRIAGE: 'Phân loại (TRIAGE)',
    INVESTIGATING: 'Đang điều tra (INVESTIGATING)',
    CONTAINED: 'Ngăn chặn (CONTAINED)',
    RECOVERED: 'Khôi phục (RECOVERED)',
    RESOLVED: 'Đã giải quyết (RESOLVED)',
    CLOSED: 'Đã đóng (CLOSED)',
    REOPENED: 'Tái mở (REOPENED)',
};

const IncidentDetailPage: React.FC = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();
    const { state } = useLocation();
    const { user } = useAuth();
    const { message } = App.useApp();
    const role = getPrimaryRole(user?.roles);
    const incidentListPath = typeof state?.incidentListPath === 'string'
        ? state.incidentListPath : roleExperience[role].incidentPath;

    const [incident, setIncident] = useState<IncidentResponse | null>(null);
    const [logs, setLogs] = useState<LogResponse[]>([]);
    const [attachments, setAttachments] = useState<AttachmentResponse[]>([]);
    const [followUps, setFollowUps] = useState<IncidentFollowUp[]>([]);
    const [assignees, setAssignees] = useState<AssigneeResponse[]>([]);
    const [auditIntegrity, setAuditIntegrity] = useState<AuditIntegrityResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [liveConnected, setLiveConnected] = useState(false);
    const [lastUpdatedAt, setLastUpdatedAt] = useState<Date | null>(null);
    const [editOpen, setEditOpen] = useState(false);
    const [editSubmitting, setEditSubmitting] = useState(false);
    const [editOutdated, setEditOutdated] = useState(false);
    const requestSequence = useRef(0);
    const refreshDetail = useRef<() => void>(() => {});
    const editOpenRef = useRef(false);
    const editBaseVersion = useRef<number | null>(null);

    const [statusForm] = Form.useForm();
    const [commentForm] = Form.useForm();
    const [iocForm] = Form.useForm();
    const [taskForm] = Form.useForm();
    const [assignForm] = Form.useForm();
    const [editForm] = Form.useForm<{ title: string; description: string }>();
    const selectedStatus = Form.useWatch('newStatus', statusForm);


    const fetchData = useCallback(async (initial = false) => {
        const requestId = ++requestSequence.current;
        if (initial) setLoading(true);
        try {
            const integrityRequest = role === 'ADMIN' || role === 'MANAGER'
                ? api.get<AuditIntegrityResponse>(`/incidents/${id}/audit-integrity`)
                : Promise.resolve({ data: null });
            const [incRes, logsRes, attRes, integrityRes, followUpRes] = await Promise.all([
                api.get<IncidentResponse>(`/incidents/${id}`),
                api.get<LogResponse[]>(`/incidents/${id}/logs`),
                api.get<AttachmentResponse[]>(`/incidents/${id}/attachments`),
                integrityRequest,
                api.get<IncidentFollowUp[]>(`/incidents/${id}/follow-ups`),
            ]);
            if (requestId !== requestSequence.current) return;
            if (editOpenRef.current && editBaseVersion.current !== incRes.data.version) {
                setEditOutdated(true);
            }
            setIncident(incRes.data);
            setLogs(logsRes.data);
            setAttachments(attRes.data);
            setFollowUps(followUpRes.data);
            setAuditIntegrity(integrityRes.data);
            setLastUpdatedAt(new Date());
        } catch (error: any) {
            if (requestId !== requestSequence.current) return;
            if (initial || error.response?.status === 403 || error.response?.status === 404) {
                message.error('Bạn không còn quyền xem sự cố này hoặc dữ liệu không khả dụng.');
                navigate(incidentListPath);
            } else {
                message.error('Không thể đồng bộ chi tiết sự cố. Vui lòng thử lại.');
            }
        } finally {
            if (requestId === requestSequence.current) setLoading(false);
        }
    }, [id, navigate, incidentListPath, role, message]);

    useEffect(() => {
        if (id) {
            void fetchData(true);
        }
        const sequence = requestSequence;
        return () => { sequence.current++; };
    }, [id, fetchData]);

    refreshDetail.current = () => { void fetchData(); };

    useEffect(() => {
        if (!id) return;
        let refreshTimer: ReturnType<typeof setTimeout> | undefined;
        const scheduleRefresh = () => {
            if (refreshTimer) clearTimeout(refreshTimer);
            refreshTimer = setTimeout(() => refreshDetail.current(), 200);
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
                setLiveConnected(true);
                client.subscribe(role === 'ANALYST' || role === 'REPORTER'
                    ? '/user/queue/incidents' : '/topic/incidents', scheduleRefresh);
                scheduleRefresh();
            },
            onWebSocketClose: () => setLiveConnected(false),
            reconnectDelay: 5000,
        });
        client.activate();
        return () => {
            if (refreshTimer) clearTimeout(refreshTimer);
            void client.deactivate();
        };
    }, [id, role]);

    const canAssignIncident = Boolean(incident && !['RESOLVED', 'CLOSED'].includes(incident.status) && (
        user?.roles.some(role => role === 'ROLE_ADMIN' || role === 'ROLE_MANAGER')
        || incident.intakeAccessible
    ));

    useEffect(() => {
        if (!canAssignIncident) {
            setAssignees([]);
            return;
        }
        api.get<AssigneeResponse[]>('/users/assignees')
            .then(response => setAssignees(response.data))
            .catch(() => message.error('Không thể tải danh sách chuyên viên xử lý'));
    }, [canAssignIncident, message]);

    const applyStatusChange = async (values: StatusChangeValues) => {
        try {
            await api.patch(`/incidents/${id}/status`, values);
            message.success('Cập nhật trạng thái thành công');
            void fetchData();
            return true;
        } catch (error) {
            const response = isAxiosError<{ message?: string }>(error) ? error.response : undefined;
            message.error(response?.data?.message || 'Cập nhật trạng thái thất bại');
            return false;
        }
    };

    const handleStatusChange = async (values: StatusChangeValues) => {
        if (await applyStatusChange(values)) statusForm.resetFields();
    };

    const handleAddComment = async (values: any) => {
        try {
            await api.post(`/incidents/${id}/comments`, {
                content: values.content
            });
            message.success('Đã thêm bình luận');
            commentForm.resetFields();
            fetchData();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Thêm bình luận thất bại');
        }
    };

    const handleAddIoC = async (values: any) => {
        try {
            await api.post(`/incidents/${id}/iocs`, values);
            message.success('Thêm IoC thành công');
            iocForm.resetFields();
            fetchData();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Thêm IoC thất bại');
        }
    };

    const handleDeleteIoC = async (iocId: number) => {
        try {
            await api.delete(`/incidents/${id}/iocs/${iocId}`);
            message.success('Xóa IoC thành công');
            fetchData();
        } catch {
            message.error('Xóa IoC thất bại');
        }
    };

    const handleAddTask = async (values: any) => {
        try {
            await api.post(`/incidents/${id}/tasks`, values);
            message.success('Thêm Task thành công');
            taskForm.resetFields();
            fetchData();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Thêm Task thất bại');
        }
    };

    const handleToggleTask = async (taskId: number) => {
        try {
            await api.patch(`/incidents/${id}/tasks/${taskId}/toggle`);
            message.success('Cập nhật Task thành công');
            fetchData();
        } catch {
            message.error('Cập nhật Task thất bại');
        }
    };

    const handleFileUpload = async (options: any) => {
        const { onSuccess, onError, file } = options;
        const formData = new FormData();
        formData.append('file', file);

        try {
            await api.post(`/incidents/${id}/attachments`, formData);
            message.success('Đính kèm file thành công');
            onSuccess('ok');
            fetchData();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Tải file lên thất bại');
            onError(error);
        }
    };

    const handleDownload = async (attachment: AttachmentResponse) => {
        try {
            const res = await api.get(`/attachments/${attachment.id}/download`, {
                responseType: 'blob'
            });
            const url = window.URL.createObjectURL(new Blob([res.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', attachment.fileName);
            document.body.appendChild(link);
            link.click();
            link.parentNode?.removeChild(link);
            window.URL.revokeObjectURL(url);
        } catch {
            message.error('Tải file thất bại');
        }
    };

    const handleRemoveAttachment = async (attachmentId: number) => {
        try {
            await api.delete(`/incidents/${id}/attachments/${attachmentId}`);
            message.success('Đã gỡ tệp đính kèm');
            void fetchData();
        } catch (error) {
            const response = isAxiosError<{ message?: string }>(error) ? error.response : undefined;
            message.error(response?.data?.message || 'Không thể gỡ tệp đính kèm');
            if (response?.status === 404) void fetchData();
        }
    };

    const handleAssign = async (values: { assigneeUserId: number; note?: string }) => {
        try {
            await api.patch(`/incidents/${id}/assign`, values);
            message.success('Phân công người xử lý thành công');
            assignForm.resetFields();
            fetchData();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Phân công người xử lý thất bại');
        }
    };

    const openEdit = () => {
        if (!incident) return;
        editBaseVersion.current = incident.version;
        editOpenRef.current = true;
        setEditOutdated(false);
        editForm.setFieldsValue({ title: incident.title, description: incident.description });
        setEditOpen(true);
    };

    const closeEdit = () => {
        editOpenRef.current = false;
        setEditOpen(false);
    };

    const reloadEditDraft = () => {
        if (!incident) return;
        editForm.setFieldsValue({ title: incident.title, description: incident.description });
        editBaseVersion.current = incident.version;
        setEditOutdated(false);
    };

    const handleEdit = async (values: { title: string; description: string }) => {
        if (editOutdated) return;
        setEditSubmitting(true);
        try {
            await api.put(`/incidents/${id}`, { ...values, expectedVersion: editBaseVersion.current });
            message.success('Đã cập nhật thông tin sự cố');
            closeEdit();
            void fetchData();
        } catch (error: any) {
            if (error.response?.status === 409) {
                setEditOutdated(true);
                void fetchData();
            }
            message.error(error.response?.data?.message || 'Không thể cập nhật thông tin sự cố');
        } finally {
            setEditSubmitting(false);
        }
    };

    if (loading || !incident) {
        return <div className="page-loading" role="status"><Spin size="small" />Đang tải sự cố…</div>;
    }

    const isPrivileged = user?.roles.some(role => role === 'ROLE_ADMIN' || role === 'ROLE_MANAGER') ?? false;
    const assigned = !!user?.roles.includes('ROLE_ANALYST') && user.username === incident.assignedToUsername;
    const writable = !['RESOLVED', 'CLOSED'].includes(incident.status);
    const showTechnicalSections = isPrivileged || assigned;
    const canManage = showTechnicalSections && writable;
    const canTriage = ['NEW', 'TRIAGE'].includes(incident.status)
        && (isPrivileged || incident.intakeAccessible);
    const canUploadEvidence = writable && (isPrivileged || assigned
        || (user?.username === incident.reportedByUsername
            && user.roles.some(role => ['ROLE_ANALYST', 'ROLE_REPORTER'].includes(role))));
    const availableStatuses = availableIncidentStatuses(incident, isPrivileged, assigned);
    const statusNoteRequired = requiresStatusNote(incident.status, selectedStatus);
    const awaitingTriage = assigned && !isPrivileged && !incident.triagedAt
        && ['NEW', 'TRIAGE', 'REOPENED'].includes(incident.status);
    const intakeNotice = awaitingTriage && <Alert type="info" showIcon
        message="Đang chờ xác nhận phân loại"
        description="Hồ sơ đã được phân công cho bạn. Sau khi Helpdesk hoặc quản lý xác nhận phân loại, bạn có thể chuyển sang Đang điều tra." />;
    const triagePanel = canTriage && <IncidentTriageForm key={incident.id + ':' + incident.triagedAt}
        incident={incident} onSaved={() => void fetchData()} />;
    const operationsPanel = <IncidentOperationsPanel incident={incident} username={user?.username}
        manager={isPrivileged} canManage={canManage} onChanged={() => void fetchData()} />;
    const followUpPanel = followUps.length > 0 && <Card size="small" title="Hậu kiểm">
        <FollowUpList items={followUps} canReassign={isPrivileged} onChanged={() => void fetchData()} />
    </Card>;

    const attachmentPanel = (
        <Card size="small" className="table-card" title="Tệp đính kèm" extra={canUploadEvidence && (
            <Upload customRequest={handleFileUpload} showUploadList={false}
                accept=".jpg,.jpeg,.png,.pdf,.txt,image/jpeg,image/png,application/pdf,text/plain">
                <Button size="small" icon={<UploadOutlined aria-hidden />}>Đính kèm tệp</Button>
            </Upload>
        )}>
            <Table<AttachmentResponse> size="small" rowKey="id" dataSource={attachments} pagination={false}
                tableLayout="fixed" locale={{ emptyText: 'Chưa có tệp đính kèm' }} columns={[
                    {
                        title: 'Tệp minh chứng',
                        render: (_, item) => (
                            <div className="attachment-row">
                                <AttachmentPreview attachmentId={item.id} contentType={item.contentType} fileName={item.fileName} />
                                <div className="data-row-summary">
                                    <strong>{item.fileName}</strong>
                                    {item.sha256 && <div className="data-muted">
                                        <Tag color="blue">Chứng cứ</Tag>
                                        {item.evidenceSource} · {format(new Date(item.collectedAt!), 'HH:mm dd/MM/yyyy')}
                                        <div style={{ overflowWrap: 'anywhere' }}>SHA-256 {item.sha256}</div>
                                    </div>}
                                    <div className="data-muted">
                                        {personName(item.uploadedByFullName, item.uploadedBy)} · {format(new Date(item.uploadedAt), 'HH:mm dd/MM')}
                                        {' · '}{(item.fileSize / 1024).toFixed(1)} KB
                                    </div>
                                </div>
                            </div>
                        ),
                    },
                    {
                        title: 'Thao tác', width: showTechnicalSections ? 228 : 126, align: 'right',
                        render: (_, item) => <Space size={0} wrap>
                            <Button type="link" size="small" icon={<DownloadOutlined aria-hidden />}
                                aria-label={`Tải về ${item.fileName}`} onClick={() => handleDownload(item)}>Tải về</Button>
                            {showTechnicalSections && !item.sha256 && <EvidenceButton incidentId={incident.id}
                                attachmentId={item.id} onSaved={() => void fetchData()} />}
                            {item.canRemove && <Popconfirm title="Gỡ tệp đính kèm?"
                                description="Tệp sẽ bị xóa khỏi sự cố."
                                okText="Gỡ tệp" cancelText="Hủy" okButtonProps={{ danger: true }}
                                onConfirm={() => handleRemoveAttachment(item.id)}>
                                <Button type="link" danger size="small"
                                    aria-label={`Gỡ ${item.fileName}`}>Gỡ</Button>
                            </Popconfirm>}
                        </Space>,
                    },
                ]} />
        </Card>
    );

    const assignmentPanel = (
        canAssignIncident && <Card size="small" title="Phân công xử lý">
            <Form form={assignForm} layout="vertical" onFinish={handleAssign}>
                <Form.Item name="assigneeUserId" label="Chuyên viên" rules={[{ required: true, message: 'Vui lòng chọn chuyên viên' }]}>
                    <Select placeholder="Chọn chuyên viên" showSearch optionFilterProp="label">
                        {assignees.map(assignee => (
                            <Option key={assignee.id} value={assignee.id} label={`${assignee.username} ${assignee.fullName || ''}`}>
                                {assignee.fullName ? `${assignee.fullName} (${assignee.username})` : assignee.username}
                            </Option>
                        ))}
                    </Select>
                </Form.Item>
                <Form.Item name="note" label="Ghi chú phân công">
                    <Input />
                </Form.Item>
                <div className="form-actions">
                    <Button type="primary" htmlType="submit">Phân công</Button>
                </div>
            </Form>
        </Card>
    );

    const statusPanel = (
        availableStatuses.length > 0 && <Card size="small" title="Cập nhật trạng thái">
            <Form form={statusForm} layout="vertical" onFinish={handleStatusChange}>
                <Form.Item name="newStatus" label="Trạng thái mới" rules={[{ required: true, message: 'Vui lòng chọn trạng thái mới' }]}>
                    <Select placeholder="Chọn trạng thái">
                        {availableStatuses.map(status => (
                            <Option key={status} value={status}>{STATUS_LABELS[status]}</Option>
                        ))}
                    </Select>
                </Form.Item>
                {selectedStatus === 'CLOSED' && <IncidentClosureFields incident={incident} />}
                <Form.Item name="note" label={statusNoteRequired ? 'Lý do hoặc tóm tắt xử lý' : 'Ghi chú (tùy chọn)'}
                    rules={statusNoteRequired ? [{ required: true, whitespace: true, message: 'Vui lòng nhập nội dung' }] : []}>
                    <Input.TextArea rows={2} maxLength={2000} />
                </Form.Item>
                <div className="form-actions">
                    <Button type="primary" htmlType="submit" icon={<SaveOutlined aria-hidden />}>Lưu trạng thái</Button>
                </div>
            </Form>
        </Card>
    );

    const activityPanel = (
        <Card size="small" title={role === 'MANAGER' ? undefined : 'Nhật ký xử lý'}
            extra={isPrivileged && auditIntegrity && <Tag color={auditIntegrity.valid ? 'success' : 'error'}>
                {auditIntegrity.valid ? `Toàn vẹn · ${auditIntegrity.checkedRecords} bản ghi` : 'Phát hiện sai lệch'}
            </Tag>}>
            {isPrivileged && auditIntegrity && !auditIntegrity.valid && <Alert type="error" showIcon className="form-alert"
                message={`Chuỗi audit không hợp lệ từ bản ghi #${auditIntegrity.firstInvalidLogId ?? 'không xác định'}`} />}
            {logs.length ? <ol className="incident-activity">
                {logs.map(log => (
                    <li key={log.id}>
                        <div className="data-row-heading">
                            <strong>{personName(log.actorFullName, log.actor)}</strong>
                            <time className="data-muted data-time" dateTime={log.timestamp}>
                                {format(new Date(log.timestamp), 'HH:mm dd/MM')}
                            </time>
                        </div>
                        <div className="data-row-heading">
                            <Tag color={log.actionType === 'COMMENT' ? 'green' : 'geekblue'}>{log.actionType}</Tag>
                            {log.oldValue && log.newValue && (
                                <Text type="secondary">
                                    [{log.actionType === 'ASSIGNMENT' ? personName(log.oldValueFullName, log.oldValue) : log.oldValue}]
                                    {' ➔ '}
                                    [{log.actionType === 'ASSIGNMENT' ? personName(log.newValueFullName, log.newValue) : log.newValue}]
                                </Text>
                            )}
                        </div>
                        {log.note && (
                            <div className="incident-note">
                                {log.note}
                            </div>
                        )}
                    </li>
                ))}
            </ol> : <p className="data-muted">Chưa có bản ghi xử lý</p>}

            {canManage && <Form form={commentForm} onFinish={handleAddComment} layout="vertical">
                <Form.Item name="content" label="Bình luận" rules={[{ required: true, message: 'Vui lòng nhập nội dung' }]}>
                    <TextArea rows={3} />
                </Form.Item>
                <div className="form-actions">
                    <Button htmlType="submit" icon={<SendOutlined aria-hidden />}>
                        Gửi bình luận
                    </Button>
                </div>
            </Form>}
        </Card>
    );

    const editDialog = (
        <Modal className="soc-dialog" title="Chỉnh sửa thông tin sự cố" open={editOpen} onCancel={closeEdit} footer={null} forceRender>
            {editOutdated && <Alert type="warning" showIcon className="form-alert"
                message="Sự cố đã được người khác cập nhật"
                description={<div className="form-notice">
                    <span>Bản nháp của bạn vẫn còn. Hãy kiểm tra thông tin mới trước khi lưu.</span>
                    <Button size="small" onClick={reloadEditDraft}>Nạp thông tin mới</Button>
                </div>} />}
            <Form form={editForm} layout="vertical" onFinish={handleEdit}>
                <Form.Item name="title" label="Tiêu đề" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tiêu đề' }, { max: 255, message: 'Tối đa 255 ký tự' }]}>
                    <Input maxLength={255} />
                </Form.Item>
                <Form.Item name="description" label="Mô tả chi tiết" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập mô tả' }, { max: 20000, message: 'Tối đa 20000 ký tự' }]}>
                    <TextArea rows={7} maxLength={20000} showCount />
                </Form.Item>
                <div className="form-actions">
                    <Button onClick={closeEdit}>Hủy</Button>
                    <Button type="primary" htmlType="submit" loading={editSubmitting} disabled={editOutdated}>Lưu thay đổi</Button>
                </div>
            </Form>
        </Modal>
    );

    const technicalPanels = showTechnicalSections && <>
        <Card size="small" className="table-card" title="Chỉ dấu xâm nhập (IoC)">
            <Table<IncidentResponse['iocs'][number]> size="small" rowKey="id" dataSource={incident.iocs}
                pagination={false} tableLayout="fixed" locale={{ emptyText: 'Chưa có IoC' }} columns={[
                    {
                        title: 'Loại', dataIndex: 'type', width: 90,
                        render: value => <Tag color="blue">{value}</Tag>,
                    },
                    {
                        title: 'Giá trị',
                        render: (_, item) => (
                            <div className="data-row-summary">
                                <strong>{item.value}</strong>
                                {item.description && <div className="data-muted">{item.description}</div>}
                                {!!item.correlatedIncidentCodes?.length && <div className="data-muted">
                                    Tương quan: {item.correlatedIncidentCodes.join(', ')}
                                </div>}
                            </div>
                        ),
                    },
                    {
                        title: 'Xóa', width: 55, align: 'right',
                        render: (_, item) => canManage && <Button danger type="link" size="small"
                            aria-label={`Xóa IoC ${item.value}`} onClick={() => handleDeleteIoC(item.id)}>Xóa</Button>,
                    },
                ]} />
            {canManage && <Form className="form-grid panel-form" form={iocForm} layout="vertical" onFinish={handleAddIoC}>
                <Form.Item name="type" label="Loại IoC" rules={[{ required: true }]}>
                    <Select placeholder="Chọn loại">
                        <Option value="IPV4">IPv4</Option>
                        <Option value="DOMAIN">Domain</Option>
                        <Option value="URL">URL</Option>
                        <Option value="MD5_HASH">MD5</Option>
                        <Option value="SHA256_HASH">SHA-256</Option>
                        <Option value="EMAIL_ADDRESS">Email</Option>
                        <Option value="FILE_PATH">Đường dẫn tệp</Option>
                    </Select>
                </Form.Item>
                <Form.Item name="value" label="Giá trị" rules={[{ required: true }]}>
                    <Input placeholder="Ví dụ: 1.1.1.1" />
                </Form.Item>
                <Form.Item className="form-span" name="description" label="Mô tả"><Input /></Form.Item>
                <div className="form-span form-actions"><Button htmlType="submit">Thêm IoC</Button></div>
            </Form>}
        </Card>

        <Card size="small" className="table-card" title="Nhiệm vụ xử lý">
            <Table<IncidentResponse['tasks'][number]> size="small" rowKey="id" dataSource={incident.tasks}
                pagination={false} tableLayout="fixed" locale={{ emptyText: 'Chưa có nhiệm vụ' }} columns={[
                    {
                        title: 'Công việc',
                        render: (_, item) => (
                            <div className="data-row-summary">
                                <strong>{item.taskName}</strong> {item.required && <Tag>Bắt buộc</Tag>}
                                <div className="data-muted">
                                    {item.waiverReason ? `Không áp dụng · ${item.waiverReason}`
                                        : item.isCompleted ? 'Đã hoàn thành' : 'Chưa hoàn thành'}
                                    {item.isCompleted && (item.completedByFullName || item.completedByUsername) &&
                                        ` · ${personName(item.completedByFullName, item.completedByUsername)}`}
                                    {item.isCompleted && item.completedAt && ` · ${format(new Date(item.completedAt), 'HH:mm dd/MM')}`}
                                </div>
                            </div>
                        ),
                    },
                    {
                        title: 'Thao tác', width: 172, align: 'right',
                        render: (_, item) => canManage && <Space size={0} wrap>
                            <Button type="link" size="small" onClick={() => handleToggleTask(item.id)}>
                                {item.waiverReason ? 'Mở lại mục' : item.isCompleted ? 'Hủy hoàn thành' : 'Hoàn thành'}
                            </Button>
                            {isPrivileged && item.required && !item.isCompleted && !item.waiverReason &&
                                <ActionNoteButton label="Không áp dụng" onSubmit={async note => {
                                    await api.post(`/incidents/${id}/tasks/${item.id}/waive`, { note });
                                    void fetchData();
                                }} />}
                        </Space>,
                    },
                ]} />
            {canManage && <Form className="panel-form" form={taskForm} layout="vertical" onFinish={handleAddTask}>
                <Form.Item name="taskName" label="Tên nhiệm vụ" rules={[{ required: true }]}>
                    <Input placeholder="Nhập tên công việc" />
                </Form.Item>
                <div className="form-actions"><Button htmlType="submit">Thêm nhiệm vụ</Button></div>
            </Form>}
        </Card>
    </>;

    if (role === 'MANAGER') {
        const hasReviewActions = incident.status === 'RESOLVED' || incident.status === 'CLOSED';
        const lastResolution = logs.findLast(log => log.actionType === 'STATUS_CHANGE'
            && ['RESOLVED', 'REOPENED'].includes(log.newValue));
        return <ManagerIncidentReview key={incident.id} incident={incident} backTo={incidentListPath}
            resolutionNote={lastResolution?.newValue === 'RESOLVED' ? lastResolution.note : undefined}
            auditWarning={auditIntegrity?.valid === false} attachments={attachmentPanel} history={activityPanel}
            coordination={<>
                {operationsPanel}{triagePanel}{assignmentPanel}{!hasReviewActions && statusPanel}{followUpPanel}
                {canManage && <>
                    <Button icon={<EditOutlined aria-hidden />} onClick={openEdit}>Sửa tiêu đề và mô tả</Button>
                    {editDialog}{technicalPanels}
                </>}
            </>}
            onStatusChange={applyStatusChange} />;
    }

    return (
        <div>
            <IncidentHeading incident={incident} backTo={incidentListPath} extras={
                <span className="data-muted connection-status">
                    <span className="soc-live-dot" data-connected={liveConnected} />
                    {liveConnected ? 'Cập nhật trực tiếp' : 'Đang kết nối lại'}
                    {lastUpdatedAt && ` · ${format(lastUpdatedAt, 'HH:mm:ss')}`}
                </span>
            } />

            {editDialog}

            <div className="incident-detail-grid">
                <div className="incident-detail-column">
                    <Card size="small" title="Thông tin sự cố" extra={canManage && <Button size="small" icon={<EditOutlined aria-hidden />} onClick={openEdit}>Chỉnh sửa</Button>}>
                        <Descriptions column={{ xs: 1, sm: 1, md: 2 }} bordered size="small">
                            <Descriptions.Item label={incident.triagedAt ? 'Mức độ đã xác nhận' : 'Mức độ tạm tính'}>
                                <IncidentTag severity={incident.severity} />
                            </Descriptions.Item>
                            {role !== 'REPORTER' && <Descriptions.Item label="Điểm rủi ro">
                                <IncidentTag severity={incident.riskLevel} score={incident.riskScore} />
                            </Descriptions.Item>}
                            {incident.reportedSeverity && <Descriptions.Item label="Mức người báo cáo ước lượng">
                                <IncidentTag severity={incident.reportedSeverity} />
                            </Descriptions.Item>}
                            {incident.triagedAt && <Descriptions.Item label="Xác nhận phân loại">
                                {format(new Date(incident.triagedAt), 'HH:mm dd/MM/yyyy')}
                            </Descriptions.Item>}
                            {incident.duplicateOfId && <Descriptions.Item label="Hồ sơ gốc">
                                <Button type="link" onClick={() => navigate(`/incidents/${incident.duplicateOfId}`)}>#{incident.duplicateOfId}</Button>
                            </Descriptions.Item>}
                            <Descriptions.Item label="Hệ thống ảnh hưởng">{incident.affectedSystem || 'N/A'}</Descriptions.Item>
                            <Descriptions.Item label="Người báo cáo">{personName(incident.reportedByFullName, incident.reportedByUsername)}</Descriptions.Item>
                            {(showTechnicalSections || incident.intakeAccessible) && <Descriptions.Item label="Người xử lý">
                                {personName(incident.assignedToFullName, incident.assignedToUsername, 'Chưa phân công')}
                            </Descriptions.Item>}
                            <Descriptions.Item label="Hạn tiếp nhận">
                                {incident.ackDueAt ? format(new Date(incident.ackDueAt), 'HH:mm dd/MM/yyyy') : 'N/A'}
                            </Descriptions.Item>
                            <Descriptions.Item label="Hạn xử lý kỹ thuật">
                                {incident.resolveDueAt ? format(new Date(incident.resolveDueAt), 'HH:mm dd/MM/yyyy') : 'N/A'}
                            </Descriptions.Item>
                            {incident.resolutionType && (
                                <Descriptions.Item label="Kết luận" span="filled">
                                    <Tag color="purple">{resolutionLabels[incident.resolutionType]}</Tag>
                                </Descriptions.Item>
                            )}
                            {incident.closedAt && <Descriptions.Item label="Đóng lúc">
                                {format(new Date(incident.closedAt), 'HH:mm dd/MM/yyyy')}
                            </Descriptions.Item>}
                            {incident.resolvedAt && (
                                <Descriptions.Item label="Giải quyết lúc" span="filled">
                                    {format(new Date(incident.resolvedAt), 'HH:mm dd/MM/yyyy')}
                                </Descriptions.Item>
                            )}
                            <Descriptions.Item label="Tạo lúc">
                                {format(new Date(incident.createdAt), 'HH:mm dd/MM/yyyy')}
                            </Descriptions.Item>
                            <Descriptions.Item label="Cập nhật lúc">
                                {format(new Date(incident.updatedAt), 'HH:mm dd/MM/yyyy')}
                            </Descriptions.Item>
                            <Descriptions.Item label="Mô tả chi tiết" span="filled">
                                <div className="incident-description">
                                    {incident.description}
                                </div>
                            </Descriptions.Item>
                        </Descriptions>

                    </Card>

                    {role !== 'REPORTER' && <Card size="small" title="Tiến độ SLA">
                        <Row gutter={[12, 12]}>
                            {(role === 'HELPDESK' || role === 'ADMIN') && <Col xs={24} md={12}>
                                <SlaProgress title="Tiếp nhận" start={incident.createdAt}
                                    due={incident.ackDueAt} completed={incident.acknowledgedAt} />
                            </Col>}
                            {role !== 'HELPDESK' && (incident.status !== 'CLOSED' || (incident.resolvedAt
                                && (!incident.resolutionType || incident.resolutionType === 'TRUE_POSITIVE'))) && <Col xs={24} md={12}>
                                <SlaProgress title="Xử lý kỹ thuật" start={incident.cycleStartedAt}
                                    due={incident.resolveDueAt} completed={incident.resolvedAt} />
                            </Col>}
                        </Row>
                    </Card>}

                    {attachmentPanel}

                    {technicalPanels}
                </div>

                <div className="incident-detail-column">
                    {intakeNotice}
                    {operationsPanel}
                    {followUpPanel}
                    {triagePanel}
                    {assignmentPanel}

                    {statusPanel}

                    {activityPanel}
                </div>
            </div>
        </div>
    );
};

const SlaProgress = ({ title, start, due, completed }: {
    title: string; start?: string; due?: string; completed?: string;
}) => {
    if (!start || !due) return <Text type="secondary">{title}: Chưa có dữ liệu</Text>;
    const startMs = new Date(start).getTime();
    const dueMs = new Date(due).getTime();
    const comparedMs = completed ? new Date(completed).getTime() : Date.now();
    const late = completed ? comparedMs > dueMs : comparedMs >= dueMs;
    const duration = Math.max(1, dueMs - startMs);
    const percent = completed ? 100 : Math.min(100, Math.max(0, ((comparedMs - startMs) / duration) * 100));
    const status = late ? 'exception' : completed ? 'success' : 'active';
    return <div>
        <div className="data-row-heading">
            <Text strong>{title}</Text>
            <Tag color={late ? 'error' : completed ? 'success' : 'processing'}>
                {late ? 'Quá hạn' : completed ? 'Đúng hạn' : 'Đang theo dõi'}
            </Tag>
        </div>
        <Progress percent={Math.round(percent)} status={status} />
        <Text type="secondary">Hạn: {format(new Date(due), 'HH:mm dd/MM/yyyy')}</Text>
    </div>;
};

export default IncidentDetailPage;
