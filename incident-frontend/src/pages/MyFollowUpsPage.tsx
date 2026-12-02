import { useCallback, useEffect, useState } from 'react';
import { Alert, Button, Card, Pagination, Space, Spin } from 'antd';
import { Link, useSearchParams } from 'react-router-dom';
import FollowUpList from '../components/FollowUpList';
import PageHeading from '../components/PageHeading';
import api from '../services/api';
import type { IncidentFollowUp, PageResponse } from '../types';
import { useAuth } from '../context/auth';

export default function MyFollowUpsPage() {
    const [tasks, setTasks] = useState<IncidentFollowUp[]>([]);
    const [loading, setLoading] = useState(false);
    const [failed, setFailed] = useState(false);
    const [total, setTotal] = useState(0);
    const [params, setParams] = useSearchParams();
    const { user } = useAuth();
    const manager = !!user?.roles.some(role => role === 'ROLE_ADMIN' || role === 'ROLE_MANAGER');
    const queue = manager && params.get('view') === 'queue';
    const page = Math.max(1, Number(params.get('page')) || 1);
    const refresh = useCallback(async () => {
        setLoading(true);
        setFailed(false);
        try {
            if (queue) {
                const { data } = await api.get<PageResponse<IncidentFollowUp>>('/incidents/follow-ups/queue',
                    { params: { page: page - 1, size: 20 } });
                setTasks(data.content);
                setTotal(data.totalElements);
                if (page > 1 && page > data.totalPages) setParams({ view: 'queue', page: String(Math.max(1, data.totalPages)) });
            } else {
                setTasks((await api.get<IncidentFollowUp[]>('/incidents/my-follow-ups')).data);
            }
        } catch {
            setFailed(true);
        } finally {
            setLoading(false);
        }
    }, [page, queue, setParams]);
    useEffect(() => { void refresh(); }, [refresh]);
    return <>
        <PageHeading title={queue ? 'Hàng hậu kiểm' : 'Hậu kiểm của tôi'} actions={<Space>
            {manager && <Link to={queue ? '/follow-ups' : '/follow-ups?view=queue'}>
                {queue ? 'Việc của tôi' : 'Tất cả việc đang chờ'}
            </Link>}
            <Button onClick={() => void refresh()} loading={loading}>Làm mới</Button>
        </Space>} />
        <Card size="small">
            {failed ? <Alert type="error" message="Không tải được các nhiệm vụ hậu kiểm" />
                : <Spin spinning={loading}>
                    <FollowUpList items={tasks} canReassign={queue} onChanged={() => void refresh()} />
                    {queue && <Pagination current={page} total={total} pageSize={20} hideOnSinglePage
                        showSizeChanger={false} onChange={next => setParams({ view: 'queue', page: String(next) })} />}
                </Spin>}
        </Card>
    </>;
}
