import React, { useState } from 'react';
import { App, Form, Input, Button } from 'antd';
import { ArrowRightOutlined, UserOutlined, LockOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/auth';
import api from '../services/api';
import type { AuthPayload } from '../services/api';
import { getHomePath } from '../config/roleExperience';
import BrandMark from '../components/BrandMark';

const LoginPage: React.FC = () => {
    const { message } = App.useApp();
    const [loading, setLoading] = useState(false);
    const { login } = useAuth();
    const navigate = useNavigate();

    const onFinish = async (values: any) => {
        setLoading(true);
        try {
            const response = await api.post<AuthPayload>('/auth/login', {
                username: values.username,
                password: values.password
            });
            const { token, username, fullName, roles } = response.data;
            login(token, { username, fullName, roles });
            message.success('Đăng nhập thành công!');
            navigate(getHomePath(roles), { replace: true });
        } catch (error: any) {
            if (error.response && error.response.data && error.response.data.message) {
                message.error(error.response.data.message);
            } else {
                message.error('Đăng nhập thất bại. Vui lòng kiểm tra lại kết nối.');
            }
        } finally {
            setLoading(false);
        }
    };

    return (
        <main className="login-screen">
            <div className="login-visual">
                <div className="soc-brand login-visual-brand"><BrandMark /></div>
                <p className="login-visual-title">Quản lý sự cố<br />an toàn thông tin</p>
            </div>
            <section className="login-panel" aria-labelledby="login-title">
                <div className="soc-brand login-mobile-brand"><BrandMark /></div>
                <h1 id="login-title" className="login-title">Đăng nhập</h1>
                <p className="login-description">Sử dụng tài khoản do quản trị viên cấp.</p>
                <Form
                    className="login-form"
                    name="login_form"
                    onFinish={onFinish}
                    layout="vertical"
                >
                    <Form.Item
                        name="username"
                        label="Tên đăng nhập"
                        rules={[{ required: true, message: 'Vui lòng nhập tên đăng nhập!' }]}
                    >
                        <Input prefix={<UserOutlined />} autoComplete="username" size="large" />
                    </Form.Item>

                    <Form.Item
                        name="password"
                        label="Mật khẩu"
                        rules={[{ required: true, message: 'Vui lòng nhập mật khẩu!' }]}
                    >
                        <Input.Password prefix={<LockOutlined />} autoComplete="current-password" size="large" />
                    </Form.Item>

                    <Form.Item>
                        <Button type="primary" htmlType="submit" block size="large" loading={loading}
                            icon={<ArrowRightOutlined aria-hidden="true" />} iconPlacement="end">Đăng nhập</Button>
                    </Form.Item>
                </Form>
            </section>
        </main>
    );
};

export default LoginPage;
