import React from 'react';
import { App, Layout, Button, Switch, Modal, Form, Input } from 'antd';
import {
    DashboardOutlined,
    UnorderedListOutlined,
    UserOutlined,
    LogoutOutlined,
    BulbOutlined,
    KeyOutlined,
    InboxOutlined,
    AuditOutlined,
    MenuFoldOutlined,
    MenuUnfoldOutlined,
    PlusOutlined,
    ThunderboltOutlined,
    TeamOutlined,
    SwapOutlined
} from '@ant-design/icons';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/auth';
import api, { BACKEND_BASE_URL, getAccessToken, refreshSession } from '../services/api';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { getPrimaryRole, roleExperience } from '../config/roleExperience';
import { personName } from '../config/personName';
import BrandMark from './BrandMark';

const { Header, Content } = Layout;

const MainLayout = ({ children, isDarkMode, onToggleTheme }: {
    children: React.ReactNode;
    isDarkMode: boolean;
    onToggleTheme: (checked: boolean) => void;
}) => {
    const navigate = useNavigate();
    const location = useLocation();
    const { user, logout } = useAuth();
    const { message } = App.useApp();
    const activeRole = getPrimaryRole(user?.roles);
    const experience = roleExperience[activeRole];
    const profileName = personName(user?.fullName, user?.username);
    const [passwordModalOpen, setPasswordModalOpen] = React.useState(false);
    const [passwordSubmitting, setPasswordSubmitting] = React.useState(false);
    const [navigationOpen, setNavigationOpen] = React.useState(true);
    const [passwordForm] = Form.useForm();

    React.useEffect(() => {
        if (!user) return;
        const client = new Client({
            webSocketFactory: () => new SockJS(`${BACKEND_BASE_URL}/ws`),
            beforeConnect: async () => {
                let token = getAccessToken();
                try {
                    token = (await refreshSession()).token;
                } catch {
                    // Fall back to the current token while it is still valid.
                }
                client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
            },
            onConnect: () => client.subscribe('/user/queue/notifications', frame => {
                message.info({ content: frame.body, duration: 8 });
            }),
            reconnectDelay: 5000,
        });
        client.activate();
        return () => { void client.deactivate(); };
    }, [user, message]);

    const handleLogout = async () => {
        await logout();
        navigate('/login');
    };

    const handleChangePassword = async (values: { oldPassword: string; newPassword: string }) => {
        setPasswordSubmitting(true);
        try {
            await api.post('/users/change-password', values);
            message.success('Đổi mật khẩu thành công. Vui lòng đăng nhập lại.');
            setPasswordModalOpen(false);
            passwordForm.resetFields();
            await handleLogout();
        } catch (error: any) {
            message.error(error.response?.data?.message || 'Đổi mật khẩu thất bại');
        } finally {
            setPasswordSubmitting(false);
        }
    };

    const menuItems: Array<{ key: string; icon: React.ReactNode; label: string }> = {
        ADMIN: [
            { key: '/users', icon: <UserOutlined />, label: 'Quản lý người dùng' },
            { key: '/incidents', icon: <UnorderedListOutlined />, label: 'Giám sát sự cố' },
        ],
        MANAGER: [
            { key: '/dashboard', icon: <DashboardOutlined />, label: 'Tổng quan SOC' },
            { key: '/incidents', icon: <UnorderedListOutlined />, label: 'Tất cả sự cố' },
        ],
        HELPDESK: [
            { key: '/incidents?status=NEW', icon: <InboxOutlined />, label: 'Chờ tiếp nhận' },
            { key: '/incidents?status=TRIAGE', icon: <UnorderedListOutlined />, label: 'Đang phân loại' },
        ],
        ANALYST: [
            { key: '/incidents?mine=ASSIGNED', icon: <AuditOutlined />, label: 'Ca được giao' },
        ],
        REPORTER: [
            { key: '/incidents?mine=REPORTED', icon: <UnorderedListOutlined />, label: 'Sự cố của tôi' },
        ],
    }[activeRole];
    const coordinationItems = [
        { key: '/incidents?mine=ESCALATED', icon: <ThunderboltOutlined />, label: 'Ca leo thang' },
        { key: '/incidents?mine=SERVICE_OWNER', icon: <TeamOutlined />, label: 'Ca cần phối hợp' },
        { key: '/follow-ups', icon: <AuditOutlined />, label: 'Hậu kiểm của tôi' },
    ];
    if (activeRole === 'ADMIN' || activeRole === 'MANAGER') {
        coordinationItems.push({ key: '/incidents?handover=true', icon: <SwapOutlined />, label: 'Cần bàn giao' });
    }
    const isIncidentDetail = location.pathname.startsWith('/incidents/') && location.pathname !== '/incidents/new';
    const previousView = isIncidentDetail && typeof location.state?.incidentListPath === 'string' ? location.state.incidentListPath : '';
    const [sectionPath, queryString] = (previousView
        || (isIncidentDetail ? experience.incidentPath : location.pathname + location.search)).split('?');
    const activeQuery = new URLSearchParams(queryString);
    const allItems = [...menuItems, ...coordinationItems];
    const selectedMenuKey = allItems.find(item => {
        const [path, query] = item.key.split('?');
        if (path !== sectionPath || !query) return false;
        return [...new URLSearchParams(query)].every(([key, value]) => activeQuery.get(key) === value);
    })?.key ?? allItems.find(item => item.key === sectionPath)?.key
        ?? menuItems.find(item => item.key.startsWith(`${sectionPath}?`))?.key;
    const renderLinks = (items: typeof menuItems) => items.map(item => (
        <Link key={item.key} to={item.key} aria-current={item.key === selectedMenuKey
            ? (isIncidentDetail ? 'location' : 'page') : undefined}>
            <span aria-hidden="true">{item.icon}</span>{item.label}
        </Link>
    ));
    return (
        <Layout className="soc-shell" data-navigation-open={navigationOpen}>
            <a className="soc-skip" href="#soc-main">Tới nội dung chính</a>
            <aside id="soc-navigation" className="soc-rail" hidden={!navigationOpen}>
                <Link to={experience.homePath} className="soc-brand soc-rail-brand"><BrandMark /></Link>
                <nav className="soc-navigation" aria-label="Điều hướng chính">
                    <div className="soc-nav-group">
                        <span className="soc-nav-label">Không gian làm việc</span>
                        {renderLinks(menuItems)}
                    </div>
                    <div className="soc-nav-group">
                        <span className="soc-nav-label">Phối hợp</span>
                        {renderLinks(coordinationItems)}
                    </div>
                </nav>
                <div className="soc-rail-actions">
                    <Link to="/incidents/new" className="soc-create-link" aria-current={location.pathname === '/incidents/new' ? 'page' : undefined}>
                        <PlusOutlined aria-hidden="true" /> Khai báo sự cố
                    </Link>
                </div>
            </aside>
            <div className="soc-workspace">
                <Header className="soc-header">
                    <div className="soc-header-main">
                        <Button type="text" icon={navigationOpen ? <MenuFoldOutlined /> : <MenuUnfoldOutlined />} aria-label="Điều hướng"
                            aria-controls="soc-navigation" aria-expanded={navigationOpen}
                            onClick={() => setNavigationOpen(open => !open)} />
                        <Link to={experience.homePath} className="soc-brand soc-compact-brand"><BrandMark /></Link>
                        <span className="soc-workspace-label">{experience.label}</span>
                    </div>
                    <div className="soc-header-actions">
                        <div className="soc-theme-control"><BulbOutlined aria-hidden="true" /><Switch size="small" checked={isDarkMode} onChange={onToggleTheme} aria-label="Chuyển giao diện sáng tối" /></div>
                        <Button type="text" icon={<KeyOutlined />} onClick={() => setPasswordModalOpen(true)} title="Đổi mật khẩu" aria-label="Đổi mật khẩu" />
                        <div className="soc-profile" title={profileName}>
                            <span className="soc-avatar" aria-hidden="true">{profileName.split(' ').at(-1)?.slice(0, 1).toUpperCase()}</span>
                            <span className="soc-profile-name">{profileName}</span>
                        </div>
                        <Button type="text" icon={<LogoutOutlined />} onClick={handleLogout} title="Đăng xuất" aria-label="Đăng xuất" />
                    </div>
                </Header>
                <Content id="soc-main" tabIndex={-1} className="soc-content">{children}</Content>
            </div>
            <Modal className="soc-dialog" title="Đổi mật khẩu" open={passwordModalOpen}
                onCancel={() => setPasswordModalOpen(false)} footer={null} destroyOnHidden>
                <Form form={passwordForm} clearOnDestroy layout="vertical" onFinish={handleChangePassword}>
                    <Form.Item name="oldPassword" label="Mật khẩu hiện tại"
                        rules={[{ required: true, message: 'Vui lòng nhập mật khẩu hiện tại' }]}>
                        <Input.Password />
                    </Form.Item>
                    <Form.Item name="newPassword" label="Mật khẩu mới" rules={[
                        { required: true }, { min: 12, max: 72 },
                        { pattern: /[A-Z]/, message: 'Cần ít nhất một chữ hoa' },
                        { pattern: /[a-z]/, message: 'Cần ít nhất một chữ thường' },
                        { pattern: /\d/, message: 'Cần ít nhất một chữ số' },
                        { pattern: /[^A-Za-z0-9]/, message: 'Cần ít nhất một ký tự đặc biệt' },
                    ]}>
                        <Input.Password />
                    </Form.Item>
                    <div className="form-actions">
                        <Button onClick={() => setPasswordModalOpen(false)}>Hủy</Button>
                        <Button type="primary" htmlType="submit" loading={passwordSubmitting}>Cập nhật mật khẩu</Button>
                    </div>
                </Form>
            </Modal>
        </Layout>
    );
};

export default MainLayout;
