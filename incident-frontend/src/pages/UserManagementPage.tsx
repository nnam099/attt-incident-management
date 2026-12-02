import React, { useEffect, useState } from 'react';
import { App, Table, Button, Dropdown, Space, Modal, Form, Input, Select, Tag, Switch, Typography, Popconfirm, Tooltip } from 'antd';
import { PlusOutlined, EditOutlined, KeyOutlined, DeleteOutlined, UserOutlined, UnlockOutlined, StopOutlined, ReloadOutlined, MoreOutlined } from '@ant-design/icons';
import api from '../services/api';
import { useAuth } from '../context/auth';
import { format } from 'date-fns';
import PageHeading from '../components/PageHeading';

const { Text } = Typography;
const { Option } = Select;

interface UserResponse {
    id: number;
    username: string;
    email: string;
    fullName: string;
    department: string;
    enabled: boolean;
    failedLoginAttempts: number;
    accountLockedUntil?: string;
    temporarilyLocked: boolean;
    roles: string[];
    createdAt: string;
}

const ROLE_COLOR_MAP: Record<string, string> = {
    ADMIN: 'red',
    MANAGER: 'purple',
    ANALYST: 'cyan',
    HELPDESK: 'orange',
    REPORTER: 'blue',
};

const UserManagementPage: React.FC = () => {
    const { user: currentUser } = useAuth();
    const { message, modal } = App.useApp();
    const [users, setUsers] = useState<UserResponse[]>([]);
    const [loading, setLoading] = useState(false);
    const [searchText, setSearchText] = useState('');
    const [emergencyTarget, setEmergencyTarget] = useState<UserResponse | null>(null);
    const [emergencySubmitting, setEmergencySubmitting] = useState(false);

    // Create/Edit Modal state
    const [isModalVisible, setIsModalVisible] = useState(false);
    const [editingUser, setEditingUser] = useState<UserResponse | null>(null);
    const [submitting, setSubmitting] = useState(false);

    // Reset Password Modal state
    const [isResetPwdModalOpen, setIsResetPwdModalOpen] = useState(false);
    const [resetPwdUser, setResetPwdUser] = useState<UserResponse | null>(null);
    const [resetPwdSubmitting, setResetPwdSubmitting] = useState(false);

    const fetchUsers = React.useCallback(async () => {
        setLoading(true);
        try {
            const res = await api.get<UserResponse[]>('/admin/users');
            setUsers(res.data);
        } catch {
            message.error('Lỗi khi tải danh sách người dùng.');
        } finally {
            setLoading(false);
        }
    }, [message]);

    useEffect(() => {
        fetchUsers();
    }, [fetchUsers]);

    const showCreateModal = () => {
        setEditingUser(null);
        setIsModalVisible(true);
    };

    const showEditModal = (user: UserResponse) => {
        setEditingUser(user);
        setIsModalVisible(true);
    };

    const handleCancel = () => {
        setIsModalVisible(false);
    };

    const onFinish = async (values: any) => {
        setSubmitting(true);
        try {
            if (editingUser) {
                // Update user and roles in one request
                await api.put(`/admin/users/${editingUser.id}`, {
                    fullName: values.fullName,
                    email: values.email,
                    department: values.department,
                    enabled: values.enabled,
                    roles: values.roles,
                });
                message.success('Cập nhật người dùng thành công');
            } else {
                // Create new user
                await api.post('/admin/users', {
                    username: values.username,
                    password: values.password,
                    email: values.email,
                    fullName: values.fullName,
                    department: values.department,
                    roles: values.roles,
                });
                message.success('Tạo người dùng mới thành công');
            }
            setIsModalVisible(false);
            fetchUsers();
        } catch (error: any) {
            if (error.response?.data?.errors) {
                const errMap = error.response.data.errors;
                const errMsgs = Object.values(errMap).join('; ');
                message.error(`Lỗi dữ liệu: ${errMsgs}`);
            } else if (error.response?.data?.message) {
                message.error(error.response.data.message);
            } else {
                message.error('Có lỗi xảy ra, vui lòng thử lại');
            }
        } finally {
            setSubmitting(false);
        }
    };

    // Quick Lock / Unlock
    const handleToggleLock = async (user: UserResponse) => {
        if (user.username === currentUser?.username) {
            message.warning('Không thể tự khóa tài khoản của chính mình');
            return;
        }
        try {
            const targetEnabled = !user.enabled;
            await api.post(`/admin/users/${user.id}/lock`, { enabled: targetEnabled });
            message.success(targetEnabled ? `Đã mở khóa tài khoản "${user.username}"` : `Đã khóa tài khoản "${user.username}"`);
            fetchUsers();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Lỗi khi cập nhật trạng thái');
        }
    };

    const handleEmergencyLock = async ({ note }: { note: string }) => {
        if (!emergencyTarget) return;
        setEmergencySubmitting(true);
        try {
            await api.post(`/admin/users/${emergencyTarget.id}/emergency-lock`, { note });
            message.success('Đã vô hiệu hóa, thu hồi phiên và đưa các ca mở vào hàng bàn giao');
            setEmergencyTarget(null);
            void fetchUsers();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Không thể khóa khẩn cấp');
        } finally {
            setEmergencySubmitting(false);
        }
    };

    // Delete User
    const handleDeleteUser = async (user: UserResponse) => {
        if (user.username === currentUser?.username) {
            message.warning('Không thể xóa tài khoản của chính mình');
            return;
        }
        try {
            await api.delete(`/admin/users/${user.id}`);
            message.success(`Đã xóa người dùng "${user.username}" thành công`);
            fetchUsers();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Lỗi khi xóa người dùng');
        }
    };

    const handleUnlockAttempts = async (user: UserResponse) => {
        try {
            await api.post(`/admin/users/${user.id}/unlock`);
            message.success(`Đã mở khóa đăng nhập cho "${user.username}"`);
            fetchUsers();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Không thể mở khóa đăng nhập');
        }
    };

    const handleRevokeSessions = async (user: UserResponse) => {
        try {
            await api.post(`/admin/users/${user.id}/revoke-sessions`);
            message.success(`Đã thu hồi toàn bộ phiên của "${user.username}"`);
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Không thể thu hồi phiên');
        }
    };

    // Reset Password Modal
    const showResetPasswordModal = (user: UserResponse) => {
        setResetPwdUser(user);
        setIsResetPwdModalOpen(true);
    };

    const handleResetPasswordSubmit = async (values: any) => {
        if (!resetPwdUser) return;
        setResetPwdSubmitting(true);
        try {
            await api.post(`/admin/users/${resetPwdUser.id}/reset-password`, {
                newPassword: values.newPassword
            });
            message.success(`Đặt lại mật khẩu cho "${resetPwdUser.username}" thành công`);
            setIsResetPwdModalOpen(false);
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Thất bại khi đặt lại mật khẩu');
        } finally {
            setResetPwdSubmitting(false);
        }
    };

    const columns = [
        {
            title: 'Tên đăng nhập',
            dataIndex: 'username',
            key: 'username',
            render: (text: string) => {
                const isCurrent = text === currentUser?.username;
                return (
                    <Space>
                        <UserOutlined />
                        <strong>{text}</strong>
                        {isCurrent && <Tag color="gold">Bạn</Tag>}
                    </Space>
                );
            },
        },
        {
            title: 'Họ tên',
            dataIndex: 'fullName',
            key: 'fullName',
            render: (val: string) => val || <Text type="secondary">Chưa cập nhật</Text>,
        },
        {
            title: 'Email',
            dataIndex: 'email',
            key: 'email',
        },
        {
            title: 'Phòng ban',
            dataIndex: 'department',
            key: 'department',
            render: (val: string) => val || <Text type="secondary">—</Text>,
        },
        {
            title: 'Vai trò',
            dataIndex: 'roles',
            key: 'roles',
            render: (roles: string[]) => (
                <Space size={[0, 4]} wrap>
                    {(roles || []).map(role => {
                        const cleanRole = role.replace('ROLE_', '');
                        const color = ROLE_COLOR_MAP[cleanRole] || 'blue';
                        return (
                            <Tag color={color} key={role}>
                                {cleanRole}
                            </Tag>
                        );
                    })}
                </Space>
            ),
        },
        {
            title: 'Trạng thái',
            dataIndex: 'enabled',
            key: 'enabled',
            render: (enabled: boolean, record: UserResponse) => {
                const isCurrent = record.username === currentUser?.username;
                return (
                    <Space orientation="vertical" size={4}>
                        {record.temporarilyLocked && <Tag color="error">Khóa tạm do đăng nhập sai</Tag>}
                    <Popconfirm
                        title={enabled ? "Vô hiệu hóa tài khoản này?" : "Kích hoạt tài khoản này?"}
                        description={enabled ? "Người dùng sẽ bị thu hồi token và không thể đăng nhập." : "Người dùng sẽ có thể đăng nhập bình thường."}
                        onConfirm={() => handleToggleLock(record)}
                        disabled={isCurrent}
                        okText="Đồng ý"
                        cancelText="Hủy"
                    >
                        <Tooltip title={isCurrent ? "Không thể tự vô hiệu hóa tài khoản" : (enabled ? "Nhấn để vô hiệu hóa" : "Nhấn để kích hoạt")}>
                            <Switch
                                size="small"
                                aria-label={`Trạng thái tài khoản ${record.username}`}
                                checked={enabled}
                                disabled={isCurrent}
                                checkedChildren="Hoạt động"
                                unCheckedChildren="Vô hiệu"
                            />
                        </Tooltip>
                    </Popconfirm>
                    </Space>
                );
            },
        },
        {
            title: 'Ngày tạo',
            dataIndex: 'createdAt',
            key: 'createdAt',
            render: (val: string) => val && <span className="data-time">{format(new Date(val), 'dd/MM/yyyy HH:mm')}</span>,
        },
        {
            title: 'Hành động',
            key: 'action',
            width: 98,
            render: (_: unknown, record: UserResponse) => (
                <Dropdown trigger={['click']} menu={{ items: [
                    { key: 'edit', icon: <EditOutlined />, label: 'Chỉnh sửa', onClick: () => showEditModal(record) },
                    { key: 'reset', icon: <KeyOutlined />, label: 'Đặt lại mật khẩu', onClick: () => showResetPasswordModal(record) },
                    record.failedLoginAttempts > 0 ? {
                        key: 'unlock', icon: <UnlockOutlined />,
                        label: record.temporarilyLocked ? 'Mở khóa đăng nhập' : `Xóa ${record.failedLoginAttempts} lần lỗi`,
                        onClick: () => handleUnlockAttempts(record),
                    } : null,
                    {
                        key: 'revoke', icon: <StopOutlined />, label: 'Thu hồi phiên',
                        onClick: () => modal.confirm({
                            title: `Thu hồi toàn bộ phiên của "${record.username}"?`,
                            content: 'Mọi access token và refresh token hiện tại sẽ mất hiệu lực.',
                            okText: 'Thu hồi', cancelText: 'Hủy',
                            onOk: () => handleRevokeSessions(record),
                        }),
                    },
                    {
                        key: 'emergency', icon: <StopOutlined />, label: 'Khóa khẩn cấp', danger: true,
                        disabled: !record.enabled || record.username === currentUser?.username,
                        onClick: () => setEmergencyTarget(record),
                    },
                    {
                        key: 'delete', icon: <DeleteOutlined />, label: 'Xóa tài khoản', danger: true,
                        disabled: record.username === currentUser?.username,
                        onClick: () => modal.confirm({
                            title: `Xóa tài khoản "${record.username}"?`,
                            content: 'Thao tác này không thể hoàn tác.',
                            okText: 'Xóa', cancelText: 'Hủy', okButtonProps: { danger: true },
                            onOk: () => handleDeleteUser(record),
                        }),
                    },
                ] }}>
                    <Button type="text" size="small" icon={<MoreOutlined />}
                        aria-label={`Hành động cho ${record.username}`} />
                </Dropdown>
            ),
        },
    ];

    const isEditMode = editingUser != null;
    const isCurrentAdminEditingSelf = editingUser?.username === currentUser?.username && isEditMode;
    const initialUserValues = editingUser ? {
        username: editingUser.username,
        email: editingUser.email,
        fullName: editingUser.fullName,
        department: editingUser.department,
        roles: editingUser.roles.map(role => role.replace('ROLE_', '')),
        enabled: editingUser.enabled,
    } : { enabled: true, roles: ['REPORTER'] };
    const filteredUsers = users.filter(user => {
        const query = searchText.trim().toLowerCase();
        if (!query) return true;
        return [user.username, user.email, user.fullName, user.department]
            .some(value => value?.toLowerCase().includes(query));
    });

    return (
        <div>
            <PageHeading title="Người dùng" actions={
                <Button type="primary" icon={<PlusOutlined aria-hidden />} onClick={showCreateModal}>Thêm người dùng</Button>
            } />

            <div className="data-toolbar">
                <Input.Search className="toolbar-search" aria-label="Tìm người dùng" allowClear placeholder="Tìm tài khoản, email, họ tên"
                    onSearch={setSearchText} onChange={event => { if (!event.target.value) setSearchText(''); }} />
                <Button icon={<ReloadOutlined />} loading={loading} onClick={fetchUsers}>Làm mới</Button>
            </div>

            <section className="data-panel" aria-label="Danh sách người dùng">
                <div className="data-panel-heading"><h2>{filteredUsers.length} người dùng</h2></div>
                <Table size="small" columns={columns} dataSource={filteredUsers} rowKey="id" loading={loading}
                    scroll={{ x: 960 }} pagination={{ pageSize: 10 }} />
            </section>

            <Modal title={emergencyTarget ? `Khóa khẩn cấp ${emergencyTarget.username}` : ''}
                open={!!emergencyTarget} destroyOnHidden footer={null}
                onCancel={() => setEmergencyTarget(null)} closable={!emergencySubmitting}
                mask={{ closable: !emergencySubmitting }} keyboard={!emergencySubmitting}>
                <Form layout="vertical" clearOnDestroy onFinish={handleEmergencyLock}>
                    <Form.Item name="note" label="Lý do cần khóa ngay"
                        rules={[{ required: true, whitespace: true, message: 'Nhập lý do khóa khẩn cấp' }]}>
                        <Input.TextArea rows={3} maxLength={2000} />
                    </Form.Item>
                    <Button danger type="primary" htmlType="submit" loading={emergencySubmitting}>Vô hiệu hóa và thu hồi phiên</Button>
                </Form>
            </Modal>

            {/* Modal Tạo / Sửa người dùng */}
            <Modal
                className="soc-dialog"
                title={isEditMode ? 'Chỉnh sửa người dùng' : 'Thêm người dùng'}
                open={isModalVisible}
                onCancel={handleCancel}
                footer={null}
                destroyOnHidden
            >
                <Form
                    key={editingUser?.id ?? 'new-user'}
                    layout="vertical"
                    onFinish={onFinish}
                    initialValues={initialUserValues}
                >
                    <Form.Item
                        name="username"
                        label="Tên đăng nhập"
                        rules={[
                            { required: true, message: 'Vui lòng nhập tên đăng nhập!' },
                            { min: 4, message: 'Tên đăng nhập phải có ít nhất 4 ký tự!' }
                        ]}
                    >
                        <Input disabled={isEditMode} placeholder="Ví dụ: nguyenvan_a" />
                    </Form.Item>

                    {!isEditMode && (
                        <Form.Item
                            name="password"
                            label="Mật khẩu"
                            rules={[
                                { required: true, message: 'Vui lòng nhập mật khẩu!' },
                                { min: 12, max: 72, message: 'Mật khẩu phải có 12-72 ký tự!' },
                                { pattern: /[A-Z]/, message: 'Mật khẩu cần ít nhất một chữ hoa!' },
                                { pattern: /[a-z]/, message: 'Mật khẩu cần ít nhất một chữ thường!' },
                                { pattern: /\d/, message: 'Mật khẩu cần ít nhất một chữ số!' },
                                { pattern: /[^A-Za-z0-9]/, message: 'Mật khẩu cần ít nhất một ký tự đặc biệt!' }
                            ]}
                        >
                            <Input.Password placeholder="Tối thiểu 12 ký tự, đủ 4 nhóm ký tự" />
                        </Form.Item>
                    )}

                    <Form.Item
                        name="email"
                        label="Email"
                        rules={[
                            { required: true, message: 'Vui lòng nhập email!' },
                            { type: 'email', message: 'Email không đúng định dạng!' }
                        ]}
                    >
                        <Input placeholder="name@domain.com" />
                    </Form.Item>

                    <Form.Item
                        name="fullName"
                        label="Họ và tên"
                    >
                        <Input placeholder="Ví dụ: Nguyễn Văn A" />
                    </Form.Item>

                    <Form.Item
                        name="department"
                        label="Phòng ban / Đơn vị"
                    >
                        <Input placeholder="Ví dụ: SOC, ATTT, CNTT" />
                    </Form.Item>

                    <Form.Item
                        name="roles"
                        label="Vai trò (Roles)"
                        rules={[{ required: true, message: 'Vui lòng chọn ít nhất 1 vai trò!' }]}
                        getValueFromEvent={(roles: string[]) => {
                            if (isCurrentAdminEditingSelf && !roles.includes('ADMIN')) {
                                message.warning('Bạn không thể tự gỡ vai trò ADMIN của chính mình');
                                return [...roles, 'ADMIN'];
                            }
                            return roles;
                        }}
                    >
                        <Select mode="multiple" placeholder="Chọn vai trò">
                            <Option value="ADMIN">Quản trị viên (ADMIN)</Option>
                            <Option value="MANAGER">Quản lý (MANAGER)</Option>
                            <Option value="ANALYST">Chuyên viên xử lý (ANALYST)</Option>
                            <Option value="HELPDESK">Tiếp nhận sự cố (HELPDESK)</Option>
                            <Option value="REPORTER">Người báo cáo (REPORTER)</Option>
                        </Select>
                    </Form.Item>

                    {isEditMode && (
                        <Form.Item
                            name="enabled"
                            label="Trạng thái tài khoản"
                            valuePropName="checked"
                        >
                            <Switch
                                checkedChildren="Hoạt động"
                                unCheckedChildren="Khóa"
                                disabled={isCurrentAdminEditingSelf}
                            />
                        </Form.Item>
                    )}

                    <div className="form-actions">
                        <Button onClick={handleCancel}>Hủy</Button>
                        <Button type="primary" htmlType="submit" loading={submitting}>
                            {isEditMode ? 'Lưu thay đổi' : 'Tạo người dùng'}
                        </Button>
                    </div>
                </Form>
            </Modal>

            {/* Modal Đặt lại mật khẩu */}
            <Modal
                className="soc-dialog"
                title={`Đặt lại mật khẩu: ${resetPwdUser?.username || ''}`}
                open={isResetPwdModalOpen}
                onCancel={() => setIsResetPwdModalOpen(false)}
                footer={null}
                destroyOnHidden
            >
                <Form
                    layout="vertical"
                    onFinish={handleResetPasswordSubmit}
                >
                    <Form.Item
                        name="newPassword"
                        label="Mật khẩu mới"
                        rules={[
                            { required: true, message: 'Vui lòng nhập mật khẩu mới!' },
                            { min: 12, max: 72, message: 'Mật khẩu phải có 12-72 ký tự!' },
                            { pattern: /[A-Z]/, message: 'Mật khẩu cần ít nhất một chữ hoa!' },
                            { pattern: /[a-z]/, message: 'Mật khẩu cần ít nhất một chữ thường!' },
                            { pattern: /\d/, message: 'Mật khẩu cần ít nhất một chữ số!' },
                            { pattern: /[^A-Za-z0-9]/, message: 'Mật khẩu cần ít nhất một ký tự đặc biệt!' }
                        ]}
                    >
                        <Input.Password placeholder="Tối thiểu 12 ký tự, đủ 4 nhóm ký tự" />
                    </Form.Item>

                    <Form.Item
                        name="confirmPassword"
                        label="Xác nhận mật khẩu mới"
                        dependencies={['newPassword']}
                        rules={[
                            { required: true, message: 'Vui lòng xác nhận lại mật khẩu!' },
                            ({ getFieldValue }) => ({
                                validator(_, value) {
                                    if (!value || getFieldValue('newPassword') === value) {
                                        return Promise.resolve();
                                    }
                                    return Promise.reject(new Error('Mật khẩu xác nhận không khớp!'));
                                },
                            }),
                        ]}
                    >
                        <Input.Password placeholder="Nhập lại mật khẩu mới" />
                    </Form.Item>

                    <div className="form-actions">
                        <Button onClick={() => setIsResetPwdModalOpen(false)}>Hủy</Button>
                        <Button type="primary" htmlType="submit" loading={resetPwdSubmitting}>Đặt lại mật khẩu</Button>
                    </div>
                </Form>
            </Modal>
        </div>
    );
};

export default UserManagementPage;
