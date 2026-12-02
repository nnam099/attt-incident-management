package com.attt.incident.service;

import com.attt.incident.dto.AttachmentResponse;
import com.attt.incident.entity.Incident;
import com.attt.incident.entity.IncidentAttachment;
import com.attt.incident.entity.User;
import com.attt.incident.exception.BadRequestException;
import com.attt.incident.exception.ResourceNotFoundException;
import com.attt.incident.repository.IncidentAttachmentRepository;
import com.attt.incident.repository.IncidentRepository;
import com.attt.incident.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttachmentService {

    private final IncidentRepository incidentRepository;
    private final IncidentAttachmentRepository attachmentRepository;
    private final IncidentAuditService auditService;
    private final UserRepository userRepository;
    private final WebSocketNotificationService wsNotificationService;
    private final IncidentEscalationService escalationService;

    // Định nghĩa thư mục lưu trữ, có thể lấy từ application.properties
    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final List<String> ALLOWED_CONTENT_TYPES = Arrays.asList(
            "image/jpeg",
            "image/png",
            "application/pdf",
            "text/plain"
    );

    @Transactional
    public AttachmentResponse uploadFile(Long incidentId, MultipartFile file, Authentication auth) {
        if (file.isEmpty()) {
            throw new BadRequestException("File tải lên không được để trống");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Kích thước file vượt quá giới hạn 10MB");
        }

        if (!ALLOWED_CONTENT_TYPES.contains(file.getContentType())) {
            throw new BadRequestException("Định dạng file không được hỗ trợ. Vui lòng tải lên ảnh (JPG, PNG), PDF hoặc TXT");
        }
        validateFileSignature(file);

        Incident incident = incidentRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sự cố với id: " + incidentId));

        // Kiểm tra quyền upload (chỉ người liên quan hoặc ADMIN/MANAGER)
        User uploader = getCurrentUser(auth);
        if (!canWriteAttachment(incident, auth, uploader)) {
            throw new AccessDeniedException("Bạn không có quyền đính kèm file cho sự cố này");
        }
        IncidentService.requireOpenIncident(incident);

        try {
            // Tạo thư mục nếu chưa tồn tại
            Path uploadPath = getUploadRoot();
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename());
            String extension = switch (file.getContentType()) {
                case "image/jpeg" -> ".jpg";
                case "image/png" -> ".png";
                case "application/pdf" -> ".pdf";
                case "text/plain" -> ".txt";
                default -> throw new BadRequestException("Định dạng file không hợp lệ");
            };

            // Sinh tên file ngẫu nhiên để tránh đè
            String storedFileName = UUID.randomUUID().toString() + extension;
            Path filePath = uploadPath.resolve(storedFileName).normalize();
            if (!filePath.startsWith(uploadPath)) {
                throw new BadRequestException("Tên file không hợp lệ");
            }

            // Lưu file xuống đĩa cứng local
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            registerRollbackCleanup(filePath);

            // Lưu thông tin vào database
            IncidentAttachment attachment = IncidentAttachment.builder()
                    .incident(incident)
                    .fileName(originalFilename)
                    .storagePath(filePath.toString())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .uploadedBy(uploader)
                    .build();

            attachment = attachmentRepository.save(attachment);

            // Ghi log
            auditService.append(incident, uploader, "ATTACHMENT_ADDED", null, originalFilename, "Đính kèm file: " + originalFilename);
            notifyAttachmentChangeAfterCommit(incident);

            return AttachmentResponse.fromEntity(attachment, true);
        } catch (IOException ex) {
            throw new RuntimeException("Lỗi khi lưu file: " + ex.getMessage(), ex);
        }
    }

    @Transactional(readOnly = true)
    public Resource downloadFile(Long attachmentId, Authentication auth) {
        IncidentAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file đính kèm với id: " + attachmentId));

        Incident incident = attachment.getIncident();

        // Kiểm tra quyền tải file
        if (!canReadAttachment(attachment, auth, getCurrentUser(auth))) {
            throw new AccessDeniedException("Bạn không có quyền tải file đính kèm của sự cố này");
        }

        try {
            Path uploadRoot = getUploadRoot();
            Path filePath = Paths.get(attachment.getStoragePath()).toAbsolutePath().normalize();
            if (!filePath.startsWith(uploadRoot)) {
                throw new ResourceNotFoundException("Vị trí file đính kèm không hợp lệ");
            }
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                if (attachment.getSha256() != null && !attachment.getSha256().equals(sha256(resource))) {
                    throw new BadRequestException("Chứng cứ không khớp mã băm đã lưu");
                }
                return resource;
            } else {
                throw new ResourceNotFoundException("Không thể đọc được file đính kèm");
            }
        } catch (ResourceNotFoundException | BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RuntimeException("Lỗi khi tải file đính kèm: " + ex.getMessage(), ex);
        }
    }

    @Transactional(readOnly = true)
    public IncidentAttachment getAttachmentMetadata(Long attachmentId) {
        return attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy file đính kèm với id: " + attachmentId));
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> getAttachmentsByIncident(Long incidentId, Authentication auth) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sự cố với id: " + incidentId));
        
        User current = getCurrentUser(auth);
        if (!IncidentAccess.canView(incident, auth, current) && !escalationService.canViewEscalation(incident, current)) {
            throw new AccessDeniedException("Bạn không có quyền xem file đính kèm của sự cố này");
        }
        
        return attachmentRepository.findByIncidentId(incidentId).stream()
                .filter(attachment -> canReadAttachment(attachment, auth, current))
                .map(attachment -> AttachmentResponse.fromEntity(attachment, canRemove(attachment, auth, current)))
                .collect(Collectors.toList());
    }

    @Transactional
    public void removeAttachment(Long incidentId, Long attachmentId, Authentication auth) {
        // Serialize attachment removals with other changes to the incident audit trail.
        Incident incident = incidentRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sự cố với id: " + incidentId));
        User actor = getCurrentUser(auth);
        if (!canWriteAttachment(incident, auth, actor)) {
            throw new AccessDeniedException("Bạn không có quyền gỡ tệp đính kèm của sự cố này");
        }
        IncidentService.requireOpenIncident(incident);

        IncidentAttachment attachment = attachmentRepository.findByIdAndIncidentId(attachmentId, incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tệp đính kèm của sự cố này"));
        if (attachment.getSha256() != null) {
            throw new BadRequestException("Tệp đã được bảo toàn làm chứng cứ");
        }
        if (!canRemove(attachment, auth, actor)) {
            throw new AccessDeniedException("Bạn không có quyền gỡ tệp đính kèm này");
        }

        String storagePath = attachment.getStoragePath();
        String fileName = attachment.getFileName();
        attachmentRepository.delete(attachment);
        auditService.append(incident, actor, "ATTACHMENT_REMOVED", fileName, null,
                "Gỡ tệp đính kèm #" + attachmentId + ": " + fileName);
        runAfterCommit(() -> removeStoredFile(attachmentId, storagePath));
        notifyAttachmentChangeAfterCommit(incident);
    }

    @Transactional
    public AttachmentResponse preserveEvidence(Long incidentId, Long attachmentId,
            com.attt.incident.dto.EvidenceRequest request, Authentication auth) {
        Incident incident = incidentRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sự cố"));
        User actor = getCurrentUser(auth);
        if (!IncidentAccess.technical(incident, auth, actor)) {
            throw new AccessDeniedException("Chỉ đội xử lý được đăng ký chứng cứ");
        }
        IncidentAttachment attachment = attachmentRepository.findByIdAndIncidentId(attachmentId, incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tệp"));
        if (attachment.getSha256() != null) throw new BadRequestException("Tệp đã được đăng ký làm chứng cứ");
        try {
            attachment.setSha256(sha256(downloadFile(attachmentId, auth)));
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể kiểm tra toàn vẹn tệp", ex);
        }
        attachment.setEvidenceSource(request.source().strip());
        attachment.setCollectedAt(com.attt.incident.util.IncidentTime.local(request.collectedAt()));
        auditService.append(incident, actor, "EVIDENCE_PRESERVED", String.valueOf(attachmentId), attachment.getSha256(),
                "Nguồn: " + attachment.getEvidenceSource() + "\nThu thập lúc: " + request.collectedAt());
        notifyAttachmentChangeAfterCommit(incident);
        return AttachmentResponse.fromEntity(attachment, false);
    }

    private String sha256(Resource resource) throws IOException {
        try (var bytes = new java.security.DigestInputStream(resource.getInputStream(),
                java.security.MessageDigest.getInstance("SHA-256"))) {
            bytes.transferTo(java.io.OutputStream.nullOutputStream());
            return java.util.HexFormat.of().formatHex(bytes.getMessageDigest().digest());
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 không khả dụng", ex);
        }
    }

    private boolean canRemove(IncidentAttachment attachment, Authentication auth, User current) {
        Incident incident = attachment.getIncident();
        return incident.getStatus() != com.attt.incident.entity.IncidentStatus.CLOSED
                && incident.getStatus() != com.attt.incident.entity.IncidentStatus.RESOLVED
                && canWriteAttachment(incident, auth, current)
                && attachment.getSha256() == null
                && (hasManagementRole(auth) || (attachment.getUploadedBy() != null
                    && current.getId().equals(attachment.getUploadedBy().getId())));
    }

    private boolean canWriteAttachment(Incident incident, Authentication auth, User current) {
        boolean reporter = incident.getReportedBy() != null && incident.getReportedBy().getId().equals(current.getId());
        boolean assignee = incident.getAssignedTo() != null && incident.getAssignedTo().getId().equals(current.getId());
        return hasManagementRole(auth) || (hasRole(auth, "ANALYST") && (reporter || assignee))
                || (hasRole(auth, "REPORTER") && reporter);
    }

    private boolean canReadAttachment(IncidentAttachment attachment, Authentication auth, User current) {
        Incident incident = attachment.getIncident();
        if (IncidentAccess.technical(incident, auth, current)) return true;
        return attachment.getSha256() == null && (IncidentAccess.intake(incident, auth, current)
                || (IncidentAccess.isUser(incident.getReportedBy(), current)
                    && IncidentAccess.isUser(attachment.getUploadedBy(), current)));
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private boolean hasManagementRole(Authentication auth) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_ADMIN") || a.equals("ROLE_MANAGER"));
    }

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Người dùng không hợp lệ"));
    }

    private void validateFileSignature(MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(8);
            String type = file.getContentType();
            boolean valid = ("application/pdf".equals(type) && header.length >= 4 && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F')
                    || ("image/png".equals(type) && header.length >= 8 && header[0] == (byte) 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G')
                    || ("image/jpeg".equals(type) && header.length >= 3 && header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF)
                    || "text/plain".equals(type);
            if (!valid) throw new BadRequestException("Nội dung file không khớp với định dạng khai báo");
        } catch (IOException e) {
            throw new BadRequestException("Không thể kiểm tra nội dung file tải lên");
        }
    }

    private Path getUploadRoot() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    private String sanitizeOriginalFilename(String filename) {
        String sanitized = filename == null ? "attachment" : Paths.get(filename).getFileName().toString();
        sanitized = sanitized.replaceAll("[\\r\\n\\u0000]", "_");
        if (sanitized.isBlank()) sanitized = "attachment";
        if (sanitized.length() > 255) {
            sanitized = sanitized.substring(0, 255);
        }
        return sanitized;
    }

    private void registerRollbackCleanup(Path filePath) {
        if (!org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) return;
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) {
                            try {
                                Files.deleteIfExists(filePath);
                            } catch (IOException ignored) {
                                // Best-effort cleanup; operational monitoring should catch leftovers.
                            }
                        }
                    }
                });
    }

    private void removeStoredFile(Long attachmentId, String storagePath) {
        try {
            Path filePath = Path.of(storagePath).toAbsolutePath().normalize();
            if (!getUploadRoot().equals(filePath.getParent())) {
                log.warn("Bỏ qua dọn tệp #{} vì vị trí nằm ngoài thư mục đính kèm", attachmentId);
                return;
            }
            if (Files.exists(filePath, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isRegularFile(filePath, LinkOption.NOFOLLOW_LINKS)) {
                log.warn("Bỏ qua dọn tệp #{} vì vị trí không phải tệp thường", attachmentId);
                return;
            }
            Files.deleteIfExists(filePath);
        } catch (IOException | RuntimeException ex) {
            log.warn("Không thể dọn tệp đính kèm #{} sau khi gỡ", attachmentId, ex);
        }
    }

    private void notifyAttachmentChangeAfterCommit(Incident incident) {
        String code = incident.getIncidentCode();
        String reporter = incident.getReportedBy() != null ? incident.getReportedBy().getUsername() : null;
        String assignee = incident.getAssignedTo() != null ? incident.getAssignedTo().getUsername() : null;
        runAfterCommit(() -> {
            try {
                wsNotificationService.notifyIncidentUpdate(code, reporter, assignee);
            } catch (RuntimeException ex) {
                log.warn("Không thể đồng bộ file đính kèm của sự cố {}", code, ex);
            }
        });
    }

    private void runAfterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        action.run();
                    }
                });
    }
}
