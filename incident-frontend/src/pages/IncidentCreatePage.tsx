import React, { useEffect, useState } from 'react';
import { App, Form, Input, Button, Select, Card, DatePicker } from 'antd';
import { SaveOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import type { IncidentResponse } from '../types';
import PageHeading from '../components/PageHeading';
import { historicalDateTimePicker, validateHistoricalDateTime } from '../config/historicalDateTime';

const { Option } = Select;
const { TextArea } = Input;

interface CategoryResponse {
    id: number;
    name: string;
    description: string;
    defaultSeverity?: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

const IncidentCreatePage: React.FC = () => {
    const { message } = App.useApp();
    const [form] = Form.useForm();
    const [loading, setLoading] = useState(false);
    const [categories, setCategories] = useState<CategoryResponse[]>([]);
    const [severityTouched, setSeverityTouched] = useState(false);
    const navigate = useNavigate();

    useEffect(() => {
        const fetchCategories = async () => {
            try {
                const res = await api.get<CategoryResponse[]>('/categories');
                setCategories(res.data);
            } catch {
                message.error('Không thể tải danh sách loại sự cố.');
            }
        };
        fetchCategories();
    }, [message]);

    const onFinish = async (values: any) => {
        setLoading(true);
        try {
            const payload = {
                ...values,
                detectedAt: values.detectedAt?.toISOString(),
            };
            const response = await api.post<IncidentResponse>('/incidents', payload);
            message.success('Khai báo sự cố thành công!');
            navigate(`/incidents/${response.data.id}`);
        } catch (error: any) {
            if (error.response?.data?.message) {
                message.error(error.response.data.message);
            } else {
                message.error('Có lỗi xảy ra khi lưu sự cố.');
            }
        } finally {
            setLoading(false);
        }
    };

    return (
        <div>
            <PageHeading title="Khai báo sự cố" backTo="/incidents" />

            <Card size="small" title="Thông tin sự cố" className="incident-form-card">
                <Form
                    className="form-grid"
                    form={form}
                    layout="vertical"
                    onFinish={onFinish}
                    initialValues={{ severity: 'MEDIUM' }}
                >
                    <Form.Item
                        className="form-span"
                        name="title"
                        label="Tiêu đề sự cố"
                        rules={[{ required: true, message: 'Vui lòng nhập tiêu đề sự cố!' }]}
                    >
                        <Input placeholder="Ví dụ: Mất kết nối mạng tại tầng 3" />
                    </Form.Item>

                    <Form.Item
                        name="categoryId"
                        label="Loại sự cố"
                        rules={[{ required: true, message: 'Vui lòng chọn loại sự cố!' }]}
                    >
                        <Select
                            placeholder="Chọn danh mục"
                            onChange={(categoryId: number) => {
                                if (!severityTouched) {
                                    const matched = categories.find(cat => cat.id === categoryId);
                                    if (matched?.defaultSeverity) {
                                        form.setFieldValue('severity', matched.defaultSeverity);
                                    }
                                }
                            }}
                        >
                            {categories.map((cat) => (
                                <Option key={cat.id} value={cat.id}>{cat.name}</Option>
                            ))}
                        </Select>
                    </Form.Item>

                    <Form.Item
                        name="severity"
                        label="Mức độ ảnh hưởng ước lượng"
                        tooltip="Mức chính thức sẽ được xác nhận ở bước phân loại"
                    >
                        <Select onChange={() => setSeverityTouched(true)}>
                            <Option value="LOW">Thấp (LOW)</Option>
                            <Option value="MEDIUM">Trung bình (MEDIUM)</Option>
                            <Option value="HIGH">Cao (HIGH)</Option>
                            <Option value="CRITICAL">Nghiêm trọng (CRITICAL)</Option>
                        </Select>
                    </Form.Item>

                    <Form.Item
                        name="affectedSystem"
                        label="Hệ thống/Thiết bị ảnh hưởng"
                    >
                        <Input placeholder="Ví dụ: Switch Core, Website bán hàng" />
                    </Form.Item>

                    <Form.Item
                        name="detectedAt"
                        label="Thời gian phát hiện"
                        rules={[validateHistoricalDateTime('Thời gian phát hiện')]}
                        tooltip="Nếu không chọn, hệ thống dùng thời điểm tạo sự cố. SLA luôn được tính từ thời gian tạo."
                    >
                        <DatePicker {...historicalDateTimePicker} showTime format="DD/MM/YYYY HH:mm:ss"
                            className="form-control-full" />
                    </Form.Item>

                    <Form.Item
                        className="form-span"
                        name="description"
                        label="Mô tả chi tiết"
                        rules={[{ required: true, message: 'Vui lòng nhập mô tả chi tiết!' }]}
                        tooltip="Ghi rõ hiện tượng, thời điểm phát hiện và các bước đã thử."
                    >
                        <TextArea rows={5} placeholder="Nhập mô tả chi tiết về sự cố" />
                    </Form.Item>

                    <div className="form-span form-actions">
                        <Button type="primary" htmlType="submit" icon={<SaveOutlined aria-hidden />} loading={loading}>
                            Tạo sự cố
                        </Button>
                    </div>
                </Form>
            </Card>
        </div>
    );
};

export default IncidentCreatePage;
