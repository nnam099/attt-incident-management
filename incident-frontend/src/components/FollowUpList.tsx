import { List, Tag } from 'antd';
import { format } from 'date-fns';
import api from '../services/api';
import type { IncidentFollowUp } from '../types';
import ActionNoteButton from './ActionNoteButton';

export default function FollowUpList({ items, onChanged, canReassign = false }: {
    items: IncidentFollowUp[];
    onChanged: () => void;
    canReassign?: boolean;
}) {
    return <List dataSource={items} rowKey={item => item.id}
        locale={{ emptyText: 'Chưa có nhiệm vụ hậu kiểm' }}
        renderItem={item => {
            const path = `/incidents/${item.incidentId}/follow-ups/${item.id}`;
            const late = !item.completedAt && Date.parse(item.dueAt) < Date.now();
            const actions = item.completedAt ? [] : [
                <ActionNoteButton key="complete" label="Hoàn tất" onSubmit={async note => {
                    await api.post(`${path}/complete`, { note });
                    onChanged();
                }} />,
                ...(canReassign ? [<ActionNoteButton key="reassign" label="Bàn giao" fieldLabel="Tài khoản nhận hậu kiểm"
                    onSubmit={async username => {
                        await api.patch(`${path}/owner`, { username });
                        onChanged();
                    }} />] : []),
            ];
            return <List.Item actions={actions}>
                <List.Item.Meta title={item.description} description={<>
                    <div>{item.incidentCode} · Lượt {item.cycleNumber} · {item.ownerUsername}</div>
                    <div>Hạn {format(new Date(item.dueAt), 'HH:mm dd/MM/yyyy')}</div>
                    {!item.ownerEnabled && !item.completedAt && <Tag color="error">Cần bàn giao</Tag>}
                    <Tag color={item.completedAt ? 'success' : late ? 'error' : 'processing'}>
                        {item.completedAt ? 'Đã hoàn tất' : late ? 'Trễ hạn' : 'Đang chờ'}
                    </Tag>
                    {item.completionNote && <div>{item.completionNote}</div>}
                </>} />
            </List.Item>;
        }} />;
}
