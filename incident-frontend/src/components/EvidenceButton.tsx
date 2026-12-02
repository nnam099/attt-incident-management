import { App, Button, DatePicker, Form, Input, Modal } from 'antd';
import { isAxiosError } from 'axios';
import type { Dayjs } from 'dayjs';
import { useState } from 'react';
import api from '../services/api';
import { historicalDateTimePicker, validateHistoricalDateTime } from '../config/historicalDateTime';

export default function EvidenceButton({ incidentId, attachmentId, onSaved }: {
    incidentId: number; attachmentId: number; onSaved: () => void;
}) {
    const { message } = App.useApp();
    const [open, setOpen] = useState(false);
    const [saving, setSaving] = useState(false);
    const save = async (fields: { source: string; collectedAt: Dayjs }) => {
        setSaving(true);
        try {
            await api.post(`/incidents/${incidentId}/attachments/${attachmentId}/evidence`, {
                source: fields.source, collectedAt: fields.collectedAt.toISOString(),
            });
            message.success('Đã bảo toàn chứng cứ');
            setOpen(false);
            onSaved();
        } catch (error) {
            message.error((isAxiosError<{ message?: string }>(error) && error.response?.data?.message)
                || 'Không thể bảo toàn chứng cứ');
        } finally {
            setSaving(false);
        }
    };
    return <>
        <Button size="small" type="link" onClick={() => setOpen(true)}>Lưu làm chứng cứ</Button>
        <Modal title="Lưu làm chứng cứ" open={open} onCancel={() => setOpen(false)}
            footer={null} destroyOnHidden closable={!saving} mask={{ closable: !saving }} keyboard={!saving}>
            <Form layout="vertical" onFinish={save} clearOnDestroy>
                <Form.Item name="source" label="Nguồn thu thập"
                    rules={[{ required: true, whitespace: true, message: 'Nhập nguồn thu thập' }]}>
                    <Input maxLength={500} />
                </Form.Item>
                <Form.Item name="collectedAt" label="Thời điểm thu thập"
                    rules={[{ required: true }, validateHistoricalDateTime('Thời điểm thu thập')]}>
                    <DatePicker {...historicalDateTimePicker} showTime />
                </Form.Item>
                <Button type="primary" htmlType="submit" loading={saving}>Bảo toàn chứng cứ</Button>
            </Form>
        </Modal>
    </>;
}
