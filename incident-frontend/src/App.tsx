import React, { Suspense, lazy, useState } from 'react';
import { App as AntApp, ConfigProvider, Spin, theme } from 'antd';
import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom';
import { useAuth } from './context/auth';
import LoginPage from './pages/LoginPage';

import MainLayout from './components/MainLayout';
import { getHomePath, getPrimaryRole } from './config/roleExperience';
import type { AppRole } from './config/roleExperience';
const IncidentListPage = lazy(() => import('./pages/IncidentListPage'));
const IncidentCreatePage = lazy(() => import('./pages/IncidentCreatePage'));
const IncidentDetailPage = lazy(() => import('./pages/IncidentDetailPage'));
const UserManagementPage = lazy(() => import('./pages/UserManagementPage'));
const DashboardPage = lazy(() => import('./pages/DashboardPage'));
const MyFollowUpsPage = lazy(() => import('./pages/MyFollowUpsPage'));

const RouteLoading = ({ label }: { label: string }) => (
    <div className="page-loading" role="status"><Spin size="small" />{label}</div>
);

const PrivateLayout = ({ isDarkMode, onToggleTheme }: {
    isDarkMode: boolean;
    onToggleTheme: (checked: boolean) => void;
}) => {
    const { isAuthenticated, isInitializing } = useAuth();
    if (isInitializing) return <RouteLoading label="Đang khôi phục phiên đăng nhập…" />;
    if (!isAuthenticated) return <Navigate to="/login" replace />;
    return (
        <MainLayout isDarkMode={isDarkMode} onToggleTheme={onToggleTheme}>
            <Suspense fallback={<RouteLoading label="Đang tải trang…" />}><Outlet /></Suspense>
        </MainLayout>
    );
};

const RequireRole = ({ children, role }: { children: React.ReactNode; role: AppRole }) => {
    const { user } = useAuth();
    if (getPrimaryRole(user?.roles) !== role) {
        return <Navigate to={getHomePath(user?.roles)} replace />;
    }
    return children;
};

const HomeRedirect = () => {
    const { user, isInitializing } = useAuth();
    if (isInitializing) return <RouteLoading label="Đang khôi phục phiên đăng nhập…" />;
    return <Navigate to={user ? getHomePath(user.roles) : '/login'} replace />;
};

const App: React.FC = () => {
    const [isDarkMode, setIsDarkMode] = useState(() => localStorage.getItem('theme') === 'dark');
    const colors = isDarkMode ? {
        ink: '#eaf3f8',
        secondary: '#a7b8c8',
        placeholder: '#97aabd',
        border: '#42586b',
        surface: '#132230',
        elevated: '#182c3d',
        disabled: '#203444',
        accent: '#63d8dc',
        accentHover: '#8ae8e9',
        accentActive: '#50c5cb',
        onAccent: '#062329',
        error: '#ff96ab',
        warning: '#f2bd67',
        success: '#66d3be',
        switchOff: '#8297b3',
        rowHover: '#1b3142',
    } : {
        ink: '#112c40',
        secondary: '#506476',
        placeholder: '#586e80',
        border: '#8397a6',
        surface: '#ffffff',
        elevated: '#ffffff',
        disabled: '#eaf0f4',
        accent: '#086e79',
        accentHover: '#075b64',
        accentActive: '#084c56',
        onAccent: '#ffffff',
        error: '#ac2944',
        warning: '#794700',
        success: '#08756b',
        switchOff: '#5b6b82',
        rowHover: '#eef8f9',
    };

    const toggleTheme = (checked: boolean) => {
        setIsDarkMode(checked);
        localStorage.setItem('theme', checked ? 'dark' : 'light');
    };

    return (
        <ConfigProvider theme={{
            algorithm: isDarkMode ? theme.darkAlgorithm : theme.defaultAlgorithm,
            token: {
                fontFamily: "Inter, 'Segoe UI', system-ui, sans-serif",
                fontSize: 14,
                colorPrimary: colors.accent,
                colorPrimaryHover: colors.accentHover,
                colorPrimaryActive: colors.accentActive,
                colorPrimaryBorder: colors.accent,
                colorLink: colors.accent,
                colorLinkHover: colors.accentHover,
                colorLinkActive: colors.accentHover,
                colorError: colors.error,
                colorWarning: colors.warning,
                colorSuccess: colors.success,
                colorInfo: colors.accent,
                colorBgContainer: colors.surface,
                colorBgElevated: colors.elevated,
                colorBgContainerDisabled: colors.disabled,
                colorBorder: colors.border,
                colorText: colors.ink,
                colorTextSecondary: colors.secondary,
                colorTextTertiary: colors.secondary,
                colorTextLabel: colors.ink,
                colorTextDescription: colors.secondary,
                colorTextPlaceholder: colors.placeholder,
                colorTextDisabled: colors.placeholder,
                colorIcon: colors.secondary,
                colorIconHover: colors.ink,
                controlOutline: colors.accent,
                colorErrorOutline: colors.error,
                colorWarningOutline: colors.warning,
                borderRadius: 8,
                controlHeight: 36,
            },
            components: {
                Button: { primaryColor: colors.onAccent, dangerColor: colors.onAccent, primaryShadow: 'none' },
                Input: { colorTextQuaternary: colors.secondary },
                Select: { colorTextQuaternary: colors.secondary },
                DatePicker: { colorTextQuaternary: colors.secondary, colorTextLightSolid: colors.onAccent },
                Segmented: {
                    trackBg: isDarkMode ? colors.elevated : colors.disabled,
                    itemColor: colors.secondary,
                    itemSelectedBg: isDarkMode ? '#294556' : colors.surface,
                    itemSelectedColor: colors.ink,
                },
                Switch: {
                    handleBg: colors.onAccent,
                    colorTextLightSolid: colors.onAccent,
                    colorTextQuaternary: colors.switchOff,
                    colorTextTertiary: colors.switchOff,
                },
                Table: { rowHoverBg: colors.rowHover },
                Form: { itemMarginBottom: 14 },
                Modal: { titleFontSize: 18 },
            },
        }}>
            <AntApp className={`soc-app ${isDarkMode ? 'dark-mode-app' : 'light-mode-app'}`}>
                <BrowserRouter>
                    <Routes>
                        <Route path="/login" element={<LoginPage />} />
                        <Route element={<PrivateLayout isDarkMode={isDarkMode} onToggleTheme={toggleTheme} />}>
                            <Route path="/dashboard" element={
                                <RequireRole role="MANAGER"><DashboardPage /></RequireRole>
                            } />
                            <Route path="/incidents" element={<IncidentListPage />} />
                            <Route path="/incidents/new" element={<IncidentCreatePage />} />
                            <Route path="/incidents/:id" element={<IncidentDetailPage />} />
                            <Route path="/follow-ups" element={<MyFollowUpsPage />} />
                            <Route path="/users" element={<RequireRole role="ADMIN"><UserManagementPage /></RequireRole>} />
                        </Route>
                        <Route path="*" element={<HomeRedirect />} />
                    </Routes>
                </BrowserRouter>
            </AntApp>
        </ConfigProvider>
    );
};

export default App;
