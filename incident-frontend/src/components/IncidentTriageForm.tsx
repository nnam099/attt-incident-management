import { useEffect, useState } from 'react';
import { App, Button, Card, Checkbox, Form, Input, InputNumber, Select } from 'antd';
import { isAxiosError } from 'axios';
import api from '../services/api';
import type { IncidentResponse, IncidentSeverity } from '../types';

type TriageFields = {
    categoryId: number;
    severity: IncidentSeverity;
    affectedSystem?: string;
    isDuplicate: boolean;
    duplicateOfId?: number;
    note: string;
};

export default function IncidentTriageForm({ incident, onSaved }: {
    incident: IncidentResponse;
    onSaved: () => void;
}) {
    const { message } = App.useApp();
    const [categories, setCategories] = useState<{ id: number; name: string }[]>([]);
    const [submitting, setSubmitting] = useState(false);
    const [form] = Form.useForm<TriageFields>();
    const isDuplicate = Form.useWatch('isDuplicate', form);

    useEffect(() => {
        let active = true;
        api.get<{ id: number; name: string }[]>('/categories').then(response => {
            if (active) setCategories(response.data);
        }).catch(() => {
            if (active) message.error('Không thể tải danh mục sự cố');
        });
        return () => { active = false; };
    }, [message]);

    const submit = async ({ isDuplicate, duplicateOfId, ...values }: TriageFields) => {
        setSubmitting(true);
        try {
            await api.patch(`/incidents/${incident.id}/triage`, {
                ...values, duplicateOfId: isDuplicate ? duplicateOfId : null,
            });
            form.resetFields(['note']);
            message.success('Đã xác nhận phân loại');
            onSaved();
        } catch (error) {
            const response = isAxiosError<{ message?: string }>(error) ? error.response : undefined;
            if (response?.status === 403 && isDuplicate) {
                form.setFields([{ name: 'duplicateOfId', errors: [
                    'Hãy chọn hồ sơ gốc bạn có quyền xem, hoặc bỏ chọn trùng lặp nếu đây là sự cố mới.',
                ] }]);
            } else {
                message.error(response?.data?.message || 'Không thể xác nhận phân loại');
            }
        } finally {
            setSubmitting(false);
        }
    };

    return <Card size="small" title="Xác nhận phân loại">
        <Form<TriageFields> form={form} layout="vertical" onFinish={submit} initialValues={{
            categoryId: incident.categoryId,
            severity: incident.severity,
            affectedSystem: incident.affectedSystem,
            isDuplicate: incident.duplicate,
            duplicateOfId: incident.duplicateOfId,
        }}>
            <Form.Item name="categoryId" label="Danh mục chính thức" rules={[{ required: true }]}>
                <Select options={categories.map(category => ({ value: category.id, label: category.name }))} />
            </Form.Item>
            <Form.Item name="severity" label="Mức độ chính thức" rules={[{ required: true }]}>
                <Select options={[
                    { value: 'LOW', label: 'Thấp' }, { value: 'MEDIUM', label: 'Trung bình' },
                    { value: 'HIGH', label: 'Cao' }, { value: 'CRITICAL', label: 'Nghiêm trọng' },
                ]} />
            </Form.Item>
            <Form.Item name="affectedSystem" label="Hệ thống bị ảnh hưởng">
                <Input maxLength={255} />
            </Form.Item>
            <Form.Item name="isDuplicate" valuePropName="checked">
                <Checkbox disabled={incident.id <= 1}>Đây là hồ sơ trùng lặp</Checkbox>
            </Form.Item>
            {isDuplicate && <Form.Item name="duplicateOfId" label="ID hồ sơ gốc" preserve={false}
                extra="Nhập số ở cuối đường dẫn của hồ sơ đã tạo trước mà bạn có quyền xem."
                rules={[
                    { required: true, message: 'Nhập ID hồ sơ gốc' },
                    { type: 'integer', min: 1, max: incident.id - 1, message: 'ID hồ sơ gốc phải nhỏ hơn ID hồ sơ hiện tại' },
                ]}>
                <InputNumber min={1} max={incident.id - 1} precision={0} />
            </Form.Item>}
            <Form.Item name="note" label="Căn cứ phân loại"
                rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập căn cứ phân loại' }]}>
                <Input.TextArea rows={3} maxLength={1500} />
            </Form.Item>
            <div className="form-actions">
                <Button type="primary" htmlType="submit" loading={submitting}>Xác nhận phân loại</Button>
            </div>
        </Form>
    </Card>;
}
