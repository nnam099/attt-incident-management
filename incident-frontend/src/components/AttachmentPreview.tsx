import { useEffect, useState } from 'react';
import { FileImageOutlined, FileOutlined, FileTextOutlined } from '@ant-design/icons';
import { Alert, Button, Image, Modal, Spin, Tooltip } from 'antd';
import api from '../services/api';

interface AttachmentPreviewProps {
    attachmentId: number;
    contentType: string | null;
    fileName: string;
}

const ImageAttachmentPreview = ({ attachmentId, fileName }: Omit<AttachmentPreviewProps, 'contentType'>) => {
    const [imageUrl, setImageUrl] = useState<string | null>(null);
    const [loadFailed, setLoadFailed] = useState(false);
    useEffect(() => {
        let active = true;
        let objectUrl: string | null = null;
        setImageUrl(null);
        setLoadFailed(false);

        void api.get<Blob>(`/attachments/${attachmentId}/download`, { responseType: 'blob' })
            .then(response => {
                if (!active) return;
                objectUrl = window.URL.createObjectURL(response.data);
                setImageUrl(objectUrl);
            })
            .catch(() => {
                if (active) setLoadFailed(true);
            });

        return () => {
            active = false;
            if (objectUrl) window.URL.revokeObjectURL(objectUrl);
        };
    }, [attachmentId]);

    if (loadFailed) {
        return (
            <Tooltip title="Không thể tải bản xem trước. Bạn vẫn có thể tải tệp về.">
                <FileImageOutlined className="attachment-icon attachment-icon-error" aria-label="Không thể tải bản xem trước" />
            </Tooltip>
        );
    }

    if (!imageUrl) {
        return <Spin size="small" aria-label="Đang tải ảnh xem trước" />;
    }

    return (
        <Image
            src={imageUrl}
            alt={fileName}
            width={42}
            height={42}
            style={{ objectFit: 'cover', borderRadius: 4 }}
            preview={{ mask: 'Xem ảnh' }}
        />
    );
};

const TEXT_PREVIEW_BYTES = 128 * 1024;

const TextAttachmentPreview = ({ attachmentId, fileName }: Omit<AttachmentPreviewProps, 'contentType'>) => {
    const [open, setOpen] = useState(false);
    const [preview, setPreview] = useState<{ text: string; truncated: boolean } | 'error' | null>(null);

    useEffect(() => {
        if (!open) return;
        const controller = new AbortController();

        void api.get<Blob>(`/attachments/${attachmentId}/download`, {
            responseType: 'blob',
            signal: controller.signal,
        }).then(async ({ data }) => {
            const truncated = data.size > TEXT_PREVIEW_BYTES;
            const bytes = await data.slice(0, TEXT_PREVIEW_BYTES).arrayBuffer();
            const text = new TextDecoder().decode(bytes, { stream: truncated });
            if (!controller.signal.aborted) setPreview({ text, truncated });
        }).catch(() => {
            if (!controller.signal.aborted) setPreview('error');
        });

        return () => controller.abort();
    }, [attachmentId, open]);

    return (
        <>
            <Button type="link" size="small" icon={<FileTextOutlined aria-hidden />}
                aria-label={`Xem nội dung ${fileName}`} onClick={() => {
                    setPreview(null);
                    setOpen(true);
                }}>Xem</Button>
            <Modal className="soc-dialog" title={<span className="attachment-preview-title">{fileName}</span>}
                open={open} onCancel={() => setOpen(false)} width={680}
                footer={<Button onClick={() => setOpen(false)}>Đóng</Button>}>
                {preview === null ? <Spin size="small" aria-label="Đang tải nội dung tệp" />
                    : preview === 'error' ? <Alert type="error" showIcon message="Không thể tải nội dung tệp." />
                        : <>
                            {preview.truncated && <Alert type="info" showIcon
                                message="Đang hiển thị 128 KB đầu tiên. Tải tệp về để xem toàn bộ." />}
                            <pre className="attachment-text-preview" tabIndex={0} aria-label="Nội dung tệp">{preview.text}</pre>
                        </>}
            </Modal>
        </>
    );
};

const AttachmentPreview = ({ attachmentId, contentType, fileName }: AttachmentPreviewProps) => {
    const mimeType = contentType?.split(';')[0].trim().toLowerCase();
    if (mimeType === 'image/jpeg' || mimeType === 'image/png') {
        return <ImageAttachmentPreview attachmentId={attachmentId} fileName={fileName} />;
    }
    if (mimeType === 'text/plain') {
        return <TextAttachmentPreview attachmentId={attachmentId} fileName={fileName} />;
    }
    return <FileOutlined className="attachment-icon" aria-label="Tệp đính kèm" />;
};

export default AttachmentPreview;
