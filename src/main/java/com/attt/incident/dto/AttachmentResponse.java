package com.attt.incident.dto;

import com.attt.incident.entity.IncidentAttachment;
import com.attt.incident.entity.User;
import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Builder
public class AttachmentResponse {
    private Long id;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private String uploadedBy;
    private String uploadedByFullName;
    private OffsetDateTime uploadedAt;
    private boolean canRemove;
    private String sha256;
    private String evidenceSource;
    private OffsetDateTime collectedAt;

    public static AttachmentResponse fromEntity(IncidentAttachment attachment, boolean canRemove) {
        User uploader = attachment.getUploadedBy();
        return AttachmentResponse.builder()
                .id(attachment.getId())
                .fileName(attachment.getFileName())
                .contentType(attachment.getContentType())
                .fileSize(attachment.getFileSize())
                .uploadedBy(uploader != null ? uploader.getUsername() : null)
                .uploadedByFullName(uploader != null ? uploader.getFullName() : null)
                .uploadedAt(com.attt.incident.util.IncidentTime.offset(attachment.getUploadedAt()))
                .canRemove(canRemove)
                .sha256(attachment.getSha256())
                .evidenceSource(attachment.getEvidenceSource())
                .collectedAt(com.attt.incident.util.IncidentTime.offset(attachment.getCollectedAt()))
                .build();
    }
}
