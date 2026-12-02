import { DatePicker, Form, Input, Select } from 'antd';
import dayjs from 'dayjs';
import type { IncidentResponse } from '../types';
import { allowedResolutions, resolutionLabels } from '../config/incidentWorkflow';

export default function IncidentClosureFields({ incident }: { incident: IncidentResponse }) {
    const form = Form.useFormInstance();
    const resolution = Form.useWatch('resolutionType', form);
    const followUpRequired = resolution === 'TRUE_POSITIVE'
        && ['HIGH', 'CRITICAL'].includes(incident.severity);
    const required = [{ required: true, whitespace: true, message: 'Vui lòng nhập nội dung' }];
    return <>
        <Form.Item name="resolutionType" label="Loại kết luận" preserve={false}
            rules={[{ required: true, message: 'Vui lòng chọn loại kết luận' }]}>
            <Select options={allowedResolutions(incident).map(value => ({ value, label: resolutionLabels[value] }))} />
        </Form.Item>
        <Form.Item name="impactSummary" label="Đánh giá tác động" preserve={false} rules={required}>
            <Input.TextArea rows={2} maxLength={2000} />
        </Form.Item>
        <Form.Item name="rootCauseAssessment" label="Nguyên nhân gốc hoặc lý do không cần RCA" preserve={false} rules={required}>
            <Input.TextArea rows={2} maxLength={2000} />
        </Form.Item>
        <Form.Item name="followUp" label="Hành động hậu kiểm" preserve={false}
            rules={followUpRequired ? required : []}>
            <Input.TextArea rows={2} maxLength={2000} />
        </Form.Item>
        {followUpRequired && <>
            <Form.Item name="followUpOwnerUsername" label="Tài khoản phụ trách hậu kiểm" preserve={false} rules={required}>
                <Input maxLength={100} />
            </Form.Item>
            <Form.Item name="followUpDueAt" label="Hạn hoàn thành hậu kiểm" preserve={false}
                rules={[{ required: true, message: 'Chọn hạn hoàn thành' }]}
                getValueFromEvent={date => date?.toISOString()}
                getValueProps={value => ({ value: value ? dayjs(value) : null })}>
                <DatePicker showTime />
            </Form.Item>
            {!incident.recoveryVerifiedAt && <Form.Item name="recoveryNotNeededReason"
                label="Lý do không cần khôi phục dịch vụ" preserve={false} rules={required}>
                <Input.TextArea rows={2} maxLength={2000} />
            </Form.Item>}
        </>}
    </>;
}
