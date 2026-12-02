import { useState } from 'react';
import { App, Button, Form, Input, Modal } from 'antd';
import { isAxiosError } from 'axios';

export default function ActionNoteButton({ label, onSubmit, danger = false, fieldLabel = 'Lý do hoặc kết quả' }: {
    label: string;
    onSubmit: (note: string) => Promise<unknown>;
    danger?: boolean;
    fieldLabel?: string;
}) {
    const { message } = App.useApp();
    const [open, setOpen] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const submit = async ({ note }: { note: string }) => {
        setSubmitting(true);
        try {
            await onSubmit(note);
            setOpen(false);
            message.success('Đã ghi nhận');
        } catch (error) {
            message.error((isAxiosError<{ message?: string }>(error) && error.response?.data?.message)
                || 'Không thể ghi nhận thao tác');
        } finally {
            setSubmitting(false);
        }
    };
    return <>
        <Button size="small" danger={danger} onClick={() => setOpen(true)}>{label}</Button>
        <Modal title={label} open={open} onCancel={() => setOpen(false)} footer={null}
            closable={!submitting} mask={{ closable: !submitting }} keyboard={!submitting} destroyOnHidden>
            <Form<{ note: string }> layout="vertical" onFinish={submit} clearOnDestroy>
                <Form.Item name="note" label={fieldLabel}
                    rules={[{ required: true, whitespace: true, message: 'Nhập nội dung trước khi xác nhận' }]}>
                    <Input.TextArea rows={3} maxLength={2000} />
                </Form.Item>
                <Button type="primary" danger={danger} htmlType="submit" loading={submitting}>Xác nhận</Button>
            </Form>
        </Modal>
    </>;
}
