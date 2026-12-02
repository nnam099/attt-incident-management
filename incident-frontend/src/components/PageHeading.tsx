import type { ReactNode } from 'react';
import { Button } from 'antd';
import { ArrowLeftOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';

export default function PageHeading({ title, backTo, actions, identifier }: {
    title: string;
    backTo?: string;
    actions?: ReactNode;
    identifier?: string;
}) {
    const navigate = useNavigate();

    return (
        <header className="page-heading">
            <div className="page-heading-main">
                {backTo && <Button className="page-back" shape="circle" aria-label="Quay lại" title="Quay lại"
                    icon={<ArrowLeftOutlined aria-hidden />} onClick={() => navigate(backTo)} />}
                <div className="page-heading-copy">
                    {identifier && <span className="incident-code">{identifier}</span>}
                    <h1 className="page-title">{title}</h1>
                </div>
            </div>
            {actions && <div className="page-actions">{actions}</div>}
        </header>
    );
}
