import { App, Button, Card, Form, Input, Select, Space, Tag } from 'antd';
import { isAxiosError } from 'axios';
import { useState } from 'react';
import api from '../services/api';
import type { IncidentResponse, IncidentSeverity } from '../types';
import ActionNoteButton from './ActionNoteButton';

type SeverityFields = { severity: IncidentSeverity; note: string; serviceOwnerUsername?: string };

export default function IncidentOperationsPanel({ incident, username, manager, canManage, onChanged }: {
    incident: IncidentResponse;
    username?: string;
    manager: boolean;
    canManage: boolean;
    onChanged: () => void;
}) {
    const { message } = App.useApp();
    const [pending, setPending] = useState(false);
    const prefix = `/incidents/${incident.id}`;
    const owner = !!username && username === incident.serviceOwnerUsername;
    const canVerify = owner && username !== incident.assignedToUsername && !incident.recoveryVerifiedAt
        && ['INVESTIGATING', 'CONTAINED'].includes(incident.status);
    if (!canManage && !canVerify && !incident.escalatedAt && !incident.needsHandover) return null;

    const update = async (fields: SeverityFields) => {
        setPending(true);
        try {
            await api.patch(`${prefix}/severity`, fields);
            message.success('Đã cập nhật điều phối');
            onChanged();
        } catch (error) {
            message.error((isAxiosError<{ message?: string }>(error) && error.response?.data?.message)
                || 'Không thể cập nhật điều phối');
        } finally {
            setPending(false);
        }
    };
    const submitNote = (path: string) => async (note: string) => {
        await api.post(`${prefix}/${path}`, { note });
        onChanged();
    };
    const intake = ['NEW', 'TRIAGE'].includes(incident.status);
    return <Card size="small" title="Leo thang và khôi phục">
        <Space wrap>
            {incident.needsHandover && <Tag color="error">Cần bàn giao</Tag>}
            {incident.escalatedAt && <Tag color={incident.escalationAcknowledgedAt ? 'success' : 'error'}>
                {incident.escalationAcknowledgedAt ? 'Đã xác nhận leo thang' : 'Chờ xác nhận leo thang'}
            </Tag>}
            {incident.escalatedAt && !incident.escalationAcknowledgedAt && incident.status !== 'CLOSED' &&
                <ActionNoteButton label="Xác nhận leo thang" onSubmit={submitNote('escalation/acknowledge')} />}
            {incident.recoveryVerifiedAt && <Tag color="success">Chủ dịch vụ đã xác nhận khôi phục</Tag>}
            {canVerify && <ActionNoteButton label="Xác nhận kết quả khôi phục" onSubmit={submitNote('recovery/verify')} />}
        </Space>
        {canManage && (!intake || manager) && <Form<SeverityFields> layout="vertical"
            key={incident.severity + ':' + incident.serviceOwnerUsername} onFinish={update}
            initialValues={{ severity: incident.severity, serviceOwnerUsername: incident.serviceOwnerUsername }}>
            <Form.Item name="severity" label="Mức độ">
                <Select disabled={intake} options={['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map(value => ({ value, label: value }))} />
            </Form.Item>
            {manager && <Form.Item name="serviceOwnerUsername" label="Tài khoản chủ dịch vụ">
                <Input maxLength={100} allowClear />
            </Form.Item>}
            <Form.Item name="note" label="Lý do cập nhật"
                rules={[{ required: true, whitespace: true, message: 'Nhập lý do cập nhật' }]}>
                <Input.TextArea rows={2} maxLength={1500} />
            </Form.Item>
            <Button htmlType="submit" loading={pending}>Lưu điều phối</Button>
        </Form>}
    </Card>;
}
