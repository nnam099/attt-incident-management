package com.attt.incident.service;

import com.attt.incident.dto.AssignRequest;
import com.attt.incident.dto.IncidentCreateRequest;
import com.attt.incident.dto.IncidentResponse;
import com.attt.incident.dto.IncidentTriageRequest;
import com.attt.incident.dto.StatusUpdateRequest;
import com.attt.incident.entity.*;
import com.attt.incident.exception.InvalidStatusTransitionException;
import com.attt.incident.exception.BadRequestException;
import com.attt.incident.exception.ResourceNotFoundException;
import com.attt.incident.repository.*;
import com.attt.incident.util.IncidentStatusTransitionValidator;
import com.attt.incident.util.IoCValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.Map;
import com.attt.incident.util.IncidentTime;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final IncidentCategoryRepository categoryRepository;
    private final IncidentAuditService auditService;
    private final UserRepository userRepository;
    private final IoCRepository iocRepository;
    private final IncidentTaskRepository taskRepository;
    private final EmailService emailService;
    private final WebSocketNotificationService wsNotificationService;
    private final IncidentCycleRepository cycleRepository;
    private final IncidentSlaPolicy slaPolicy;
    private final IncidentEscalationService escalationService;
    private final IncidentFollowUpRepository followUpRepository;

    @Transactional
    public IncidentResponse createIncident(IncidentCreateRequest request, Authentication auth) {
        User reporter = getCurrentUser(auth);

        if (request.getCreatedAt() != null && !isPrivileged(auth)) {
            throw new BadRequestException("Chỉ ADMIN hoặc MANAGER được phép đặt thời gian tạo sự cố");
        }

        IncidentCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại sự cố"));

        IncidentSeverity severity = request.getSeverity() != null
                ? request.getSeverity()
                : category.getDefaultSeverity() != null ? category.getDefaultSeverity() : IncidentSeverity.MEDIUM;

        LocalDateTime baseTime = request.getCreatedAt() != null
                ? IncidentTime.local(request.getCreatedAt()) : IncidentTime.now();
        LocalDateTime detectedAt = IncidentTime.local(request.getDetectedAt());
        if (detectedAt != null && detectedAt.isAfter(baseTime)) {
            throw new BadRequestException("Thời điểm phát hiện không được sau thời điểm khai báo");
        }

        Incident incident = Incident.builder()
                .incidentCode(generateIncidentCode())
                .title(request.getTitle())
                .description(request.getDescription())
                .reportedTitle(request.getTitle())
                .reportedDescription(request.getDescription())
                .intakeDepartment(reporter.getDepartment())
                .affectedSystem(request.getAffectedSystem())
                .category(category)
                .severity(severity)
                .reportedSeverity(request.getSeverity())
                .status(IncidentStatus.NEW)
                .reportedBy(reporter)
                .detectedAt(detectedAt != null ? detectedAt : baseTime)
                .ackDueAt(slaPolicy.acknowledgementDeadline(baseTime, severity))
                .resolveDueAt(slaPolicy.resolutionDeadline(baseTime, severity))
                .cycleStartedAt(baseTime)
                .createdAt(baseTime)
                .updatedAt(baseTime)
                .build();

        Incident savedIncident = incidentRepository.save(incident);

        auditService.append(savedIncident, reporter, "CREATE", null, IncidentStatus.NEW.name(), "Khai báo sự cố mới");

        IncidentResponse response = toResponse(savedIncident, auth, false);
        afterCommit(() -> {
            wsNotificationService.notifyIncidentUpdate(response);
            sendNewIncidentEmails(savedIncident, reporter);
        });

        return response;
    }

    @Transactional
    public IncidentResponse triageIncident(Long incidentId, IncidentTriageRequest request, Authentication auth) {
        User actor = getCurrentUser(auth);
        if (!isPrivileged(auth) && !hasRole(auth, RoleName.HELPDESK)) {
            throw new AccessDeniedException("Bạn không có quyền xác nhận phân loại");
        }
        Incident incident = getIncidentForUpdate(incidentId);
        if (!isPrivileged(auth) && !IncidentAccess.intake(incident, auth, actor)) {
            throw new AccessDeniedException("Hồ sơ nằm ngoài hàng tiếp nhận được giao");
        }
        IncidentStatus oldStatus = incident.getStatus();
        if (oldStatus != IncidentStatus.NEW && oldStatus != IncidentStatus.TRIAGE) {
            throw new BadRequestException("Chỉ xác nhận phân loại sự cố mới hoặc đang phân loại");
        }
        IncidentCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy loại sự cố"));
        Incident duplicate = null;
        if (request.getDuplicateOfId() != null) {
            if (request.getDuplicateOfId() >= incidentId) {
                throw new BadRequestException("Hồ sơ gốc phải được tạo trước hồ sơ trùng lặp");
            }
            duplicate = getIncidentOrThrow(request.getDuplicateOfId());
            if (!IncidentAccess.canView(duplicate, auth, actor)) {
                throw new AccessDeniedException("Bạn không có quyền xem hồ sơ gốc");
            }
            if (duplicate.getDuplicateOf() != null) {
                throw new BadRequestException("Vui lòng chọn hồ sơ gốc của sự cố trùng lặp");
            }
        }
        LocalDateTime now = IncidentTime.now();
        String previous = triageSummary(incident);
        boolean needsPlaybook = incident.getTriagedAt() == null
                || incident.getCategory() == null || !Objects.equals(incident.getCategory().getId(), category.getId());
        incident.setCategory(category);
        incident.setSeverity(request.getSeverity());
        incident.setAffectedSystem(request.getAffectedSystem());
        incident.setDuplicateOf(duplicate);
        incident.setTriagedAt(now);
        incident.setStatus(IncidentStatus.TRIAGE);
        if (incident.getAcknowledgedAt() == null) incident.setAcknowledgedAt(now);
        // The acknowledgement target measures intake against the original report.
        incident.setResolveDueAt(slaPolicy.resolutionDeadline(incident.getCycleStartedAt(), request.getSeverity()));
        if (needsPlaybook) createPlaybookTasks(incident);
        if (oldStatus != IncidentStatus.TRIAGE) {
            auditService.append(incident, actor, "STATUS_CHANGE", oldStatus.name(), "TRIAGE", null);
        }
        auditService.append(incident, actor, "TRIAGE_CONFIRMED", null, null,
                "Trước: " + previous + "\nSau: " + triageSummary(incident) + "\nLý do: " + request.getNote());
        evaluateEscalation(incident, actor, now);
        return notifyStatusAfterCommit(incident, auth);
    }

    @Transactional
    public IncidentResponse changeSeverity(Long id, com.attt.incident.dto.IncidentSeverityRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(id);
        User actor = getCurrentUser(auth);
        if (!IncidentAccess.technical(incident, auth, actor)) {
            throw new AccessDeniedException("Chỉ đội xử lý được đánh giá lại mức độ");
        }
        requireOpenIncident(incident);
        IncidentSeverity previous = incident.getSeverity();
        if (previous != request.severity()) {
            if (IncidentAccess.isIntake(incident.getStatus())) {
                throw new BadRequestException("Xác nhận mức độ tại bước phân loại");
            }
            if (request.severity().compareTo(previous) < 0 && !isPrivileged(auth)) {
                throw new AccessDeniedException("Chỉ quản lý được hạ mức độ");
            }
            incident.setSeverity(request.severity());
            LocalDateTime target = slaPolicy.resolutionDeadline(incident.getCycleStartedAt(), request.severity());
            if (incident.getResolveDueAt() == null || target.isBefore(incident.getResolveDueAt())) {
                incident.setResolveDueAt(target);
            }
            auditService.append(incident, actor, "SEVERITY_CHANGED", previous.name(), request.severity().name(), request.note());
        }
        if (request.serviceOwnerUsername() != null) {
            if (!isPrivileged(auth)) throw new AccessDeniedException("Chỉ quản lý được chọn chủ dịch vụ");
            String username = request.serviceOwnerUsername().strip();
            User owner = username.isEmpty() ? null : userRepository.findByUsername(username)
                    .filter(User::isEnabled).orElseThrow(() -> new BadRequestException("Chủ dịch vụ phải có tài khoản hoạt động"));
            User oldOwner = incident.getServiceOwner();
            if (owner != oldOwner) {
                incident.setServiceOwner(owner);
                incident.setRecoveryVerifiedAt(null);
                auditService.append(incident, actor, "SERVICE_OWNER_CHANGED", oldOwner == null ? null : oldOwner.getUsername(),
                        owner == null ? null : owner.getUsername(), request.note());
                if (owner != null && incident.getEscalatedAt() != null && incident.getSeverity() == IncidentSeverity.CRITICAL) {
                    String code = incident.getIncidentCode();
                    afterCommit(() -> escalationService.send(code, null, owner));
                }
            }
        }
        if (incident.getTriagedAt() != null) evaluateEscalation(incident, actor, IncidentTime.now());
        return notifyStatusAfterCommit(incident, auth);
    }

    private void evaluateEscalation(Incident incident, User actor, LocalDateTime now) {
        if (incident.getSeverity() != IncidentSeverity.CRITICAL || incident.getDuplicateOf() != null) {
            incident.setEscalatedAt(null);
            incident.setEscalationAcknowledgedAt(null);
            return;
        }
        if (incident.getEscalatedAt() != null) return;
        incident.setEscalatedAt(now);
        auditService.append(incident, actor, "CRITICAL_ESCALATED", null, "CRITICAL", "Yêu cầu trực xử lý xác nhận");
        String code = incident.getIncidentCode();
        User assignee = incident.getAssignedTo();
        User owner = incident.getServiceOwner();
        afterCommit(() -> escalationService.send(code, assignee, owner));
    }

    @Transactional
    public IncidentResponse acknowledgeEscalation(Long id, String note, Authentication auth) {
        Incident incident = getIncidentForUpdate(id);
        User actor = getCurrentUser(auth);
        if (!isPrivileged(auth) && !IncidentAccess.assigned(incident, auth, actor)
                && !IncidentAccess.isUser(incident.getServiceOwner(), actor) && !escalationService.isOnCall(actor)) {
            throw new AccessDeniedException("Bạn không phải người nhận leo thang");
        }
        if (incident.getEscalatedAt() == null || incident.getEscalationAcknowledgedAt() != null
                || incident.getStatus() == IncidentStatus.CLOSED) {
            throw new BadRequestException("Hồ sơ không có yêu cầu xác nhận đang chờ");
        }
        incident.setEscalationAcknowledgedAt(IncidentTime.now());
        auditService.append(incident, actor, "CRITICAL_ACKNOWLEDGED", null, null, note);
        return notifyStatusAfterCommit(incident, auth);
    }

    @Transactional
    public IncidentResponse verifyRecovery(Long id, String note, Authentication auth) {
        Incident incident = getIncidentForUpdate(id);
        User actor = getCurrentUser(auth);
        if (!IncidentAccess.isUser(incident.getServiceOwner(), actor)
                || IncidentAccess.isUser(incident.getAssignedTo(), actor)) {
            throw new AccessDeniedException("Cần xác nhận từ chủ dịch vụ độc lập với chuyên viên xử lý");
        }
        if (incident.getStatus() != IncidentStatus.CONTAINED && incident.getStatus() != IncidentStatus.INVESTIGATING) {
            throw new BadRequestException("Chỉ xác nhận khôi phục khi đang điều tra hoặc đã cô lập");
        }
        incident.setRecoveryVerifiedAt(IncidentTime.now());
        auditService.append(incident, actor, "RECOVERY_VERIFIED", null, null, note);
        return notifyStatusAfterCommit(incident, auth);
    }

    private String triageSummary(Incident incident) {
        return String.format("%s / %s / %s / trùng hồ sơ: %s",
                incident.getCategory() == null ? "Chưa phân loại" : incident.getCategory().getName(),
                incident.getSeverity(), Objects.toString(incident.getAffectedSystem(), "—"),
                incident.getDuplicateOf() == null ? "—" : incident.getDuplicateOf().getIncidentCode());
    }

    private void sendNewIncidentEmails(Incident incident, User reporter) {
        // 1. Gửi email xác nhận cho người báo cáo
        if (reporter.getEmail() != null) {
            String subject = "[Xác nhận] Đã tiếp nhận khai báo sự cố: " + incident.getIncidentCode();
            String body = String.format("Chào %s,\n\nHệ thống đã tiếp nhận sự cố '%s' của bạn.\nMã sự cố: %s.\nChúng tôi sẽ xử lý trong thời gian sớm nhất.",
                    reporter.getFullName() != null ? reporter.getFullName() : reporter.getUsername(),
                    incident.getTitle(),
                    incident.getIncidentCode());
            emailService.sendEmail(reporter.getEmail(), subject, body);
        }

        // 2. Thông báo cho đội HELPDESK
        java.util.List<User> helpdesks = userRepository.findByRoleName(RoleName.HELPDESK).stream()
                .filter(user -> Objects.equals(user.getDepartment(), incident.getIntakeDepartment())).toList();
        String hdSubject = "[Sự cố mới] " + incident.getIncidentCode() + " cần được xử lý";
        String hdBody = String.format("Sự cố mới đã được khai báo bởi %s.\nMã: %s\nTiêu đề: %s\nVui lòng đăng nhập hệ thống để tiếp nhận và phân công.",
                reporter.getUsername(), incident.getIncidentCode(), incident.getTitle());
        
        for (User hd : helpdesks) {
            if (hd.getEmail() != null) {
                emailService.sendEmail(hd.getEmail(), hdSubject, hdBody);
            }
        }
    }

    @Transactional
    public IncidentResponse changeStatus(Long incidentId, StatusUpdateRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        User actor = getCurrentUser(auth);

        enforceStatusChangePermission(incident, request.getNewStatus(), auth);

        IncidentStatus oldStatus = incident.getStatus();
        IncidentStatus newStatus = request.getNewStatus();

        if (newStatus == IncidentStatus.CLOSED && request.getResolutionType() == null) {
            throw new BadRequestException("Vui lòng chọn loại kết luận trước khi đóng sự cố");
        }

        if (!IncidentStatusTransitionValidator.isValidTransition(oldStatus, newStatus)) {
            throw new InvalidStatusTransitionException(
                    String.format("Không thể chuyển trạng thái từ %s sang %s", oldStatus, newStatus));
        }

        if ((oldStatus == IncidentStatus.NEW || oldStatus == IncidentStatus.TRIAGE)
                && newStatus == IncidentStatus.CLOSED
                && request.getResolutionType() == ResolutionType.TRUE_POSITIVE) {
            throw new BadRequestException(
                    "Sự cố thực sự (TRUE_POSITIVE) phải qua điều tra và giải quyết trước khi đóng; chỉ đóng nhanh cho báo động giả hoặc nhận diện nhầm");
        }

        validateWorkflow(incident, request, actor);
        LocalDateTime now = IncidentTime.now();
        java.util.List<String> resetTasks = new java.util.ArrayList<>();
        String releasedAssignee = null;
        incident.setStatus(newStatus);
        
        // Cập nhật AcknowledgedAt nếu chuyển sang TRIAGE hoặc INVESTIGATING
        if ((newStatus == IncidentStatus.TRIAGE || newStatus == IncidentStatus.INVESTIGATING) 
                && incident.getAcknowledgedAt() == null) {
            incident.setAcknowledgedAt(now);
        }

        if (newStatus == IncidentStatus.CLOSED) {
            incident.setClosedAt(now);
            incident.setResolutionType(request.getResolutionType());
            if (incident.getAcknowledgedAt() == null) incident.setAcknowledgedAt(now);
        } else if (newStatus == IncidentStatus.RESOLVED) {
            incident.setResolvedAt(now);
            incident.setResolvedBy(actor);
        } else if (newStatus == IncidentStatus.REOPENED) {
            cycleRepository.save(IncidentCycle.builder()
                    .incident(incident).cycleNumber(incident.getCycleNumber())
                    .startedAt(incident.getCycleStartedAt()).resolveDueAt(incident.getResolveDueAt())
                    .resolvedAt(incident.getResolvedAt()).closedAt(incident.getClosedAt())
                    .resolutionType(incident.getResolutionType()).severity(incident.getSeverity()).build());
            incident.setCycleNumber(incident.getCycleNumber() + 1);
            incident.setCycleStartedAt(now);
            incident.setResolveDueAt(slaPolicy.resolutionDeadline(now, incident.getSeverity()));
            if (incident.getResolutionType() != ResolutionType.TRUE_POSITIVE) incident.setTriagedAt(null);
            if (incident.getAssignedTo() != null) {
                User assignee = userRepository.findByIdForUpdate(incident.getAssignedTo().getId()).orElse(null);
                if (assignee == null || !assignee.isEnabled() || !hasRole(assignee, RoleName.ANALYST)) {
                    releasedAssignee = incident.getAssignedTo().getUsername();
                    incident.setAssignedTo(null);
                }
            }
            for (IncidentTask task : incident.getTasks()) {
                if (task.isRequired() && (task.isCompleted() || task.getWaiverReason() != null)) {
                    resetTasks.add(task.getTaskName());
                    task.setCompleted(false);
                    task.setCompletedAt(null);
                    task.setCompletedBy(null);
                    task.setWaiverReason(null);
                }
            }
            incident.setDuplicateOf(null);
            incident.setClosedAt(null);
            incident.setResolvedAt(null);
            incident.setResolvedBy(null);
            incident.setResolutionType(null);
            incident.setEscalatedAt(null);
            incident.setEscalationAcknowledgedAt(null);
            incident.setRecoveryVerifiedAt(null);
            if (incident.getTriagedAt() != null) evaluateEscalation(incident, actor, now);
        } else if (oldStatus == IncidentStatus.RESOLVED) {
            incident.setResolvedAt(null);
            incident.setResolvedBy(null);
        }
        if (newStatus == IncidentStatus.INVESTIGATING) {
            incident.setRecoveryVerifiedAt(null);
        }
        if (oldStatus == IncidentStatus.INVESTIGATING && newStatus == IncidentStatus.TRIAGE) {
            incident.setTriagedAt(null);
        }
        incidentRepository.save(incident);

        auditService.append(incident, actor, "STATUS_CHANGE", oldStatus.name(), newStatus.name(), request.getNote());
        if (releasedAssignee != null) {
            auditService.append(incident, actor, "ASSIGNMENT", releasedAssignee, null,
                    "Bỏ phân công khi mở lại vì chuyên viên không còn đủ điều kiện");
            String previousAssignee = releasedAssignee;
            afterCommit(() -> wsNotificationService.notifyPreviousAssignee(previousAssignee, null));
        }
        if (!resetTasks.isEmpty()) {
            auditService.append(incident, actor, "CHECKLIST_RESET", null, null, String.join("\n", resetTasks));
        }
        if (newStatus == IncidentStatus.CLOSED) {
            if (requiresFollowUp(incident, request)) {
                User followUpOwner = activeFollowUpOwner(request.getFollowUpOwnerUsername());
                followUpRepository.save(IncidentFollowUp.builder().incident(incident).cycleNumber(incident.getCycleNumber())
                        .description(request.getFollowUp().strip()).owner(followUpOwner)
                        .dueAt(IncidentTime.local(request.getFollowUpDueAt())).build());
                auditService.append(incident, actor, "FOLLOW_UP_ASSIGNED", null, followUpOwner.getUsername(),
                        "Hạn: " + request.getFollowUpDueAt());
            }
            auditService.append(incident, actor, "CLOSURE_REVIEW", null, request.getResolutionType().name(),
                    "Tác động: " + request.getImpactSummary().strip()
                    + "\nNguyên nhân gốc hoặc lý do miễn RCA: " + request.getRootCauseAssessment().strip()
                    + (request.getFollowUp() == null || request.getFollowUp().isBlank() ? ""
                        : "\nHậu kiểm: " + request.getFollowUp().strip())
                    + (request.getRecoveryNotNeededReason() == null || request.getRecoveryNotNeededReason().isBlank() ? ""
                        : "\nKhông cần khôi phục: " + request.getRecoveryNotNeededReason().strip()));
        }
        if (newStatus == IncidentStatus.CLOSED || newStatus == IncidentStatus.REOPENED) {
            User reporter = incident.getReportedBy();
            if (reporter != null && reporter.isEnabled() && reporter.getEmail() != null) {
                String state = newStatus == IncidentStatus.CLOSED ? "đã đóng" : "được mở lại";
                String code = incident.getIncidentCode();
                afterCommit(() -> emailService.sendEmail(reporter.getEmail(), "Cập nhật hồ sơ " + code,
                        "Hồ sơ " + code + " " + state + ". Vui lòng đăng nhập để xem tiến độ."));
            }
        }

        return notifyStatusAfterCommit(incident, auth);
    }

    private IncidentResponse notifyStatusAfterCommit(Incident incident, Authentication auth) {
        IncidentResponse response = toResponse(incident, auth, false);
        notifyDetailChangeAfterCommit(incident);
        return response;
    }

    private void validateWorkflow(Incident incident, StatusUpdateRequest request, User actor) {
        IncidentStatus next = request.getNewStatus();
        if (next == IncidentStatus.INVESTIGATING
                && incident.getStatus() != IncidentStatus.RESOLVED
                && (incident.getTriagedAt() == null || incident.getDuplicateOf() != null
                    || incident.getAssignedTo() == null || !incident.getAssignedTo().isEnabled()
                    || !hasRole(incident.getAssignedTo(), RoleName.ANALYST))) {
            throw new BadRequestException("Cần xác nhận phân loại và phân công Analyst đang hoạt động trước khi điều tra; hồ sơ trùng lặp phải được chuyển duyệt đóng");
        }
        if (next == IncidentStatus.RESOLVED && incident.getTasks().stream()
                .anyMatch(task -> task.isRequired() && !task.isCompleted() && task.getWaiverReason() == null)) {
            throw new BadRequestException("Cần hoàn thành các nhiệm vụ bắt buộc trước khi trình duyệt");
        }
        if (next == IncidentStatus.RECOVERED) {
            if (incident.getRecoveryVerifiedAt() == null) {
                throw new BadRequestException("Chủ dịch vụ phải xác nhận kiểm tra khôi phục");
            }
            requireText(request.getNote(), "Ghi kết quả khôi phục trước khi chuyển trạng thái");
        }
        if (next == IncidentStatus.RESOLVED || next == IncidentStatus.CLOSED || next == IncidentStatus.REOPENED
                || (next == IncidentStatus.TRIAGE && incident.getStatus() == IncidentStatus.INVESTIGATING)
                || (next == IncidentStatus.INVESTIGATING && incident.getStatus() == IncidentStatus.RESOLVED)) {
            requireText(request.getNote(), "Vui lòng nhập lý do hoặc tóm tắt xử lý");
        }
        if (next == IncidentStatus.CLOSED) {
            if ((incident.getDuplicateOf() != null) != (request.getResolutionType() == ResolutionType.DUPLICATE)) {
                throw new BadRequestException("Kết luận trùng lặp phải khớp với hồ sơ gốc đã xác nhận ở bước phân loại");
            }
            if (incident.getStatus() == IncidentStatus.RESOLVED && incident.getTasks().stream()
                    .anyMatch(task -> task.isRequired() && !task.isCompleted() && task.getWaiverReason() == null)) {
                throw new BadRequestException("Hồ sơ còn nhiệm vụ bắt buộc chưa hoàn thành");
            }
            requireText(request.getImpactSummary(), "Vui lòng ghi nhận đánh giá tác động");
            requireText(request.getRootCauseAssessment(), "Vui lòng ghi nguyên nhân gốc hoặc lý do không cần RCA");
            if (requiresFollowUp(incident, request)) {
                if (IncidentAccess.isUser(incident.getResolvedBy(), actor)) {
                    throw new BadRequestException("Ca mức cao cần người duyệt khác người trình duyệt");
                }
                if (incident.getEscalatedAt() != null && incident.getEscalationAcknowledgedAt() == null) {
                    throw new BadRequestException("Cần xác nhận leo thang trước khi đóng ca nghiêm trọng");
                }
                requireText(request.getFollowUp(), "Vui lòng ghi bài học hoặc kế hoạch hậu kiểm cho sự cố mức cao");
                requireText(request.getFollowUpOwnerUsername(), "Vui lòng chọn người phụ trách hậu kiểm");
                if (request.getFollowUpDueAt() == null) throw new BadRequestException("Vui lòng ghi hạn hoàn thành hậu kiểm");
                if (incident.getStatus() == IncidentStatus.RESOLVED && incident.getRecoveryVerifiedAt() == null) {
                    requireText(request.getRecoveryNotNeededReason(), "Xác nhận khôi phục hoặc giải trình vì sao không cần khôi phục");
                }
            }
        }
    }

    private boolean requiresFollowUp(Incident incident, StatusUpdateRequest request) {
        return request.getResolutionType() == ResolutionType.TRUE_POSITIVE
                && (incident.getSeverity() == IncidentSeverity.HIGH || incident.getSeverity() == IncidentSeverity.CRITICAL);
    }

    private User activeFollowUpOwner(String username) {
        return userRepository.findByUsername(username.strip()).filter(User::isEnabled)
                .orElseThrow(() -> new BadRequestException("Người phụ trách hậu kiểm phải có tài khoản hoạt động"));
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new BadRequestException(message);
    }

    @Transactional
    public IncidentResponse assignIncident(Long incidentId, AssignRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        User actor = getCurrentUser(auth);

        if (!isPrivileged(auth)) {
            if (!IncidentAccess.intake(incident, auth, actor)) {
                throw new AccessDeniedException("Bạn không có quyền phân công sự cố");
            }
            if (incident.getStatus() != IncidentStatus.NEW && incident.getStatus() != IncidentStatus.TRIAGE) {
                throw new AccessDeniedException("HELPDESK chỉ được phân công sự cố mới hoặc đang triage");
            }
        }
        requireOpenIncident(incident);

        User assignee = userRepository.findByIdForUpdate(request.getAssigneeUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người xử lý được chọn"));

        if (!assignee.isEnabled() || !hasRole(assignee, RoleName.ANALYST)) {
            throw new BadRequestException("Chỉ có thể phân công cho tài khoản ANALYST đang hoạt động");
        }

        String oldAssignee = incident.getAssignedTo() != null ? incident.getAssignedTo().getUsername() : null;
        incident.setAssignedTo(assignee);
        incidentRepository.save(incident);

        auditService.append(incident, actor, "ASSIGNMENT", oldAssignee != null ? oldAssignee : "chưa phân công", assignee.getUsername(), request.getNote());

        IncidentResponse response = toResponse(incident, auth, false);
        afterCommit(() -> {
            wsNotificationService.notifyIncidentUpdate(response);
            wsNotificationService.notifyPreviousAssignee(oldAssignee, assignee.getUsername());
            wsNotificationService.notifyUserAssignment(assignee.getUsername(), response);
        });

        return response;
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncident(Long incidentId, Authentication auth) {
        Incident incident = getIncidentOrThrow(incidentId);
        checkViewPermission(incident, auth);
        return toResponse(incident, auth, true);
    }

    private Incident getIncidentOrThrow(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sự cố với id: " + id));
    }

    private Incident getIncidentForUpdate(Long id) {
        return incidentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sự cố với id: " + id));
    }

    static void requireOpenIncident(Incident incident) {
        if (incident.getStatus() == IncidentStatus.CLOSED || incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new BadRequestException("Hồ sơ đang chờ duyệt hoặc đã đóng. Cần đưa về xử lý trước khi chỉnh sửa");
        }
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<IncidentResponse> getIncidents(
            IncidentStatus status, IncidentSeverity severity, Long assigneeId, IncidentMineScope mine,
            String queryText, boolean overdue,
            org.springframework.data.domain.Pageable pageable, Authentication auth) {
        return getIncidents(status, severity, assigneeId, mine, queryText, overdue, false, pageable, auth);
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<IncidentResponse> getIncidents(
            IncidentStatus status, IncidentSeverity severity, Long assigneeId, IncidentMineScope mine,
            String queryText, boolean overdue, boolean handover,
            org.springframework.data.domain.Pageable pageable, Authentication auth) {
        
        User currentUser = getCurrentUser(auth);
        if (handover && !isPrivileged(auth)) throw new AccessDeniedException("Hàng bàn giao dành cho quản lý");
        boolean onCall = escalationService.isOnCall(currentUser);
        org.springframework.data.jpa.domain.Specification<Incident> spec = (root, query, cb) -> {
            java.util.List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (severity != null) {
                predicates.add(cb.equal(root.get("severity"), severity));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.join("assignedTo").get("id"), assigneeId));
            }
            if (mine == IncidentMineScope.ASSIGNED) {
                predicates.add(cb.equal(root.join("assignedTo", jakarta.persistence.criteria.JoinType.LEFT).get("id"), currentUser.getId()));
            } else if (mine == IncidentMineScope.REPORTED) {
                predicates.add(cb.equal(root.join("reportedBy").get("id"), currentUser.getId()));
            } else if (mine == IncidentMineScope.SERVICE_OWNER) {
                predicates.add(cb.equal(root.get("serviceOwner").get("id"), currentUser.getId()));
            } else if (mine == IncidentMineScope.ESCALATED) {
                predicates.add(cb.isNotNull(root.get("escalatedAt")));
                predicates.add(cb.notEqual(root.get("status"), IncidentStatus.CLOSED));
            }
            if (queryText != null && !queryText.isBlank()) {
                String pattern = "%" + queryText.trim().toLowerCase(java.util.Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("incidentCode")), pattern),
                        cb.like(cb.lower(root.get(isPrivileged(auth) ? "title" : "reportedTitle")), pattern)
                ));
            }
            if (handover) {
                predicates.add(cb.notEqual(root.get("status"), IncidentStatus.CLOSED));
                predicates.add(cb.isFalse(root.join("assignedTo").get("enabled")));
            }
            if (overdue) {
            LocalDateTime now = IncidentTime.now();
                jakarta.persistence.criteria.Predicate ackOverdue = cb.and(
                        cb.equal(root.get("status"), IncidentStatus.NEW),
                        cb.isNull(root.get("acknowledgedAt")),
                        cb.lessThanOrEqualTo(root.get("ackDueAt"), now));
                jakarta.persistence.criteria.Predicate resolveOverdue = cb.and(
                        root.get("status").in(IncidentStatus.RESOLVED, IncidentStatus.CLOSED).not(),
                        cb.lessThanOrEqualTo(root.get("resolveDueAt"), now));
                predicates.add(cb.or(ackOverdue, resolveOverdue));
            }

            if (!isPrivileged(auth)) {
                var visible = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
                visible.add(cb.equal(root.get("reportedBy").get("id"), currentUser.getId()));
                visible.add(cb.equal(root.join("serviceOwner", jakarta.persistence.criteria.JoinType.LEFT).get("id"), currentUser.getId()));
                if (hasRole(auth, RoleName.ANALYST)) {
                    visible.add(cb.equal(root.join("assignedTo", jakarta.persistence.criteria.JoinType.LEFT).get("id"), currentUser.getId()));
                }
                if (hasRole(auth, RoleName.HELPDESK)) {
                    var department = root.get("intakeDepartment");
                    visible.add(cb.and(root.get("status").in(IncidentStatus.NEW, IncidentStatus.TRIAGE),
                            currentUser.getDepartment() == null ? cb.isNull(department)
                                    : cb.equal(department, currentUser.getDepartment())));
                }
                if (onCall) {
                    visible.add(cb.and(cb.isNotNull(root.get("escalatedAt")),
                            cb.notEqual(root.get("status"), IncidentStatus.CLOSED)));
                }
                predicates.add(cb.or(visible.toArray(jakarta.persistence.criteria.Predicate[]::new)));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        return incidentRepository.findAll(spec, pageable)
                .map(incident -> toResponse(incident, auth, false, currentUser));
    }

    @Transactional
    public IncidentResponse updateIncident(Long incidentId, com.attt.incident.dto.IncidentUpdateRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        if (!canManageIncident(incident, auth)) {
            throw new AccessDeniedException("Bạn không có quyền chỉnh sửa sự cố này");
        }
        requireOpenIncident(incident);
        if (incident.getVersion() != request.getExpectedVersion()) {
            throw new org.springframework.orm.ObjectOptimisticLockingFailureException(Incident.class, incidentId);
        }

        User actor = getCurrentUser(auth);
        String oldTitle = incident.getTitle();
        String oldDescription = incident.getDescription();
        
        incident.setTitle(request.getTitle());
        incident.setDescription(request.getDescription());
        incident = incidentRepository.save(incident);

        String changedFields = (java.util.Objects.equals(oldTitle, request.getTitle()) ? "" : "tiêu đề")
                + (java.util.Objects.equals(oldDescription, request.getDescription()) ? ""
                : (java.util.Objects.equals(oldTitle, request.getTitle()) ? "" : ", ") + "mô tả");
        auditService.append(incident, actor, "UPDATE", oldTitle, request.getTitle(),
                changedFields.isBlank() ? "Không thay đổi thông tin" : "Đã cập nhật " + changedFields);

        IncidentResponse response = toResponse(incident, auth, false);
        afterCommit(() -> wsNotificationService.notifyIncidentUpdate(response));
        return response;
    }

    @Transactional(readOnly = true)
    public java.util.List<com.attt.incident.dto.LogResponse> getIncidentLogs(Long incidentId, Authentication auth) {
        Incident incident = getIncidentOrThrow(incidentId);
        checkViewPermission(incident, auth);

        var logs = incident.getLogs();
        var assigneeUsernames = logs.stream().filter(log -> "ASSIGNMENT".equals(log.getActionType()))
                .flatMap(log -> Stream.of(log.getOldValue(), log.getNewValue()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, String> assigneeNames = assigneeUsernames.isEmpty() ? Map.of()
                : userRepository.findByUsernameIn(assigneeUsernames).stream()
                        .filter(user -> user.getFullName() != null)
                        .collect(Collectors.toMap(User::getUsername, User::getFullName));

        boolean canViewInternalReview = IncidentAccess.technical(incident, auth, getCurrentUser(auth));
        return logs.stream().filter(log -> canViewInternalReview
                || java.util.Set.of("CREATE", "STATUS_CHANGE").contains(log.getActionType())
                || (log.getActionType().startsWith("ATTACHMENT_") && log.getPerformedBy() != null
                    && auth.getName().equals(log.getPerformedBy().getUsername()))).map(log -> {
            User actor = log.getPerformedBy();
            boolean assignment = "ASSIGNMENT".equals(log.getActionType());
            return com.attt.incident.dto.LogResponse.builder()
                    .id(log.getId())
                    .actionType(log.getActionType())
                    .oldValue(log.getOldValue())
                    .newValue(log.getNewValue())
                    .oldValueFullName(assignment && log.getOldValue() != null ? assigneeNames.get(log.getOldValue()) : null)
                    .newValueFullName(assignment && log.getNewValue() != null ? assigneeNames.get(log.getNewValue()) : null)
                    .note(canViewInternalReview ? log.getNote() : null)
                    .actor(canViewInternalReview && actor != null ? actor.getUsername() : "SOC")
                    .actorFullName(canViewInternalReview && actor != null ? actor.getFullName() : null)
                    .timestamp(IncidentTime.offset(log.getCreatedAt()))
                    .build();
        }).toList();
    }

    @Transactional(readOnly = true)
    public com.attt.incident.dto.AuditIntegrityResponse verifyAuditIntegrity(Long incidentId, Authentication auth) {
        if (!isPrivileged(auth)) throw new AccessDeniedException("Chỉ quản lý được kiểm tra audit");
        Incident incident = getIncidentOrThrow(incidentId);
        checkViewPermission(incident, auth);
        IncidentAuditService.IntegrityResult result = auditService.verify(incidentId);
        return new com.attt.incident.dto.AuditIntegrityResponse(
                result.valid(), result.checkedRecords(), result.firstInvalidLogId());
    }

    @Transactional
    public com.attt.incident.dto.LogResponse addComment(Long incidentId, com.attt.incident.dto.CommentRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        if (!canManageIncident(incident, auth)) {
            throw new AccessDeniedException("Bạn không có quyền bình luận trên sự cố này");
        }
        requireOpenIncident(incident);

        User actor = getCurrentUser(auth);
        
        IncidentLog log = auditService.append(
                incident, actor, "COMMENT", null, null, request.getContent());
        notifyDetailChangeAfterCommit(incident);

        return com.attt.incident.dto.LogResponse.builder()
                .id(log.getId())
                .actionType(log.getActionType())
                .note(log.getNote())
                .actor(actor.getUsername())
                .actorFullName(actor.getFullName())
                .timestamp(IncidentTime.offset(log.getCreatedAt()))
                .build();
    }

    @Transactional
    public com.attt.incident.dto.IoCResponse addIoC(Long incidentId, com.attt.incident.dto.IoCRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        if (!canManageIncident(incident, auth)) {
            throw new AccessDeniedException("Bạn không có quyền thêm IoC");
        }
        requireOpenIncident(incident);

        String normalizedValue = IoCValidator.normalizeAndValidate(request.getType(), request.getValue());
        if (iocRepository.existsByIncidentIdAndTypeAndValueIgnoreCaseAndStatus(
                incident.getId(), request.getType(), normalizedValue, com.attt.incident.entity.IoCStatus.ACTIVE)) {
            throw new BadRequestException("IoC này đã tồn tại trên sự cố hiện tại");
        }

        IoC ioc = IoC.builder()
                .incident(incident)
                .type(request.getType())
                .value(normalizedValue)
                .description(request.getDescription())
                .build();
        
        ioc = iocRepository.save(ioc);

        auditService.append(incident, getCurrentUser(auth), "ADD_IOC", null, ioc.getValue(), "Thêm IoC mới: " + ioc.getType());
        notifyDetailChangeAfterCommit(incident);

        java.util.List<String> correlatedCodes = iocRepository.findCorrelatedIncidentCodes(
                ioc.getType(), ioc.getValue(), incident.getId(), isPrivileged(auth), getCurrentUser(auth).getId());

        return com.attt.incident.dto.IoCResponse.builder()
                .id(ioc.getId())
                .type(ioc.getType())
                .value(ioc.getValue())
                .description(ioc.getDescription())
                .createdAt(IncidentTime.offset(ioc.getCreatedAt()))
                .correlatedIncidentCodes(correlatedCodes != null ? correlatedCodes : java.util.Collections.emptyList())
                .build();
    }

    @Transactional
    public void deleteIoC(Long incidentId, Long iocId, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        if (!canManageIncident(incident, auth)) {
            throw new AccessDeniedException("Bạn không có quyền xóa IoC");
        }
        requireOpenIncident(incident);

        IoC ioc = iocRepository.findById(iocId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy IoC"));

        if (!ioc.getIncident().getId().equals(incident.getId())) {
            throw new BadRequestException("IoC không thuộc về sự cố này");
        }
        if (ioc.getStatus() == com.attt.incident.entity.IoCStatus.REMOVED) {
            throw new BadRequestException("IoC đã được loại bỏ trước đó");
        }

        User actor = getCurrentUser(auth);
        ioc.setStatus(com.attt.incident.entity.IoCStatus.REMOVED);
        ioc.setRemovedAt(IncidentTime.now());
        ioc.setRemovedBy(actor);
        iocRepository.save(ioc);
        auditService.append(incident, actor, "REMOVE_IOC", ioc.getValue(), null, "Đánh dấu IoC đã loại bỏ: " + ioc.getType());
        notifyDetailChangeAfterCommit(incident);
    }

    @Transactional
    public com.attt.incident.dto.TaskResponse addTask(Long incidentId, com.attt.incident.dto.TaskRequest request, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        if (!canManageIncident(incident, auth)) {
            throw new AccessDeniedException("Bạn không có quyền thêm Task");
        }
        requireOpenIncident(incident);

        IncidentTask task = IncidentTask.builder()
                .incident(incident)
                .taskName(request.getTaskName())
                .isCompleted(false)
                .build();

        task = taskRepository.save(task);

        auditService.append(incident, getCurrentUser(auth), "ADD_TASK", null, task.getTaskName(), "Thêm nhiệm vụ mới");
        notifyDetailChangeAfterCommit(incident);

        return com.attt.incident.dto.TaskResponse.builder()
                .id(task.getId())
                .taskName(task.getTaskName())
                .required(task.isRequired())
                .isCompleted(task.isCompleted())
                .build();
    }

    @Transactional
    public com.attt.incident.dto.TaskResponse toggleTask(Long incidentId, Long taskId, Authentication auth) {
        Incident incident = getIncidentForUpdate(incidentId);
        if (!canManageIncident(incident, auth)) {
            throw new AccessDeniedException("Bạn không có quyền cập nhật Task");
        }
        requireOpenIncident(incident);
        User actor = getCurrentUser(auth);

        IncidentTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Task"));

        if (!task.getIncident().getId().equals(incident.getId())) {
            throw new BadRequestException("Task không thuộc về sự cố này");
        }

        boolean wasCompleted = task.isCompleted();
        task.setCompleted(task.getWaiverReason() == null && !wasCompleted);
        task.setWaiverReason(null);
        if (task.isCompleted()) {
            task.setCompletedAt(IncidentTime.now());
            task.setCompletedBy(actor);
        } else {
            task.setCompletedAt(null);
            task.setCompletedBy(null);
        }

        task = taskRepository.save(task);

        auditService.append(incident, actor, "UPDATE_TASK", String.valueOf(wasCompleted), String.valueOf(task.isCompleted()), "Cập nhật trạng thái nhiệm vụ: " + task.getTaskName());
        notifyDetailChangeAfterCommit(incident);

        return taskResponse(task);
    }

    @Transactional
    public com.attt.incident.dto.TaskResponse waiveTask(Long id, Long taskId, String note, Authentication auth) {
        if (!isPrivileged(auth)) throw new AccessDeniedException("Chỉ quản lý được duyệt mục không áp dụng");
        Incident incident = getIncidentForUpdate(id);
        requireOpenIncident(incident);
        IncidentTask task = taskRepository.findById(taskId).filter(t -> t.getIncident().getId().equals(id))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhiệm vụ"));
        if (!task.isRequired() || task.isCompleted() || task.getWaiverReason() != null) {
            throw new BadRequestException("Chỉ miễn mục bắt buộc đang chờ xử lý");
        }
        task.setWaiverReason(note.strip());
        auditService.append(incident, getCurrentUser(auth), "TASK_WAIVED", String.valueOf(taskId), task.getTaskName(), note);
        notifyDetailChangeAfterCommit(incident);
        return taskResponse(task);
    }

    @Transactional(readOnly = true)
    public java.util.List<com.attt.incident.dto.IncidentFollowUpResponse> getFollowUps(Long id, Authentication auth) {
        User actor = getCurrentUser(auth);
        return followUpRepository.findByIncidentIdOrderByCycleNumberDesc(id).stream()
                .filter(task -> isPrivileged(auth) || IncidentAccess.isUser(task.getOwner(), actor))
                .map(com.attt.incident.dto.IncidentFollowUpResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public java.util.List<com.attt.incident.dto.IncidentFollowUpResponse> getMyFollowUps(Authentication auth) {
        return followUpRepository.findByOwnerIdAndCompletedAtIsNullOrderByDueAt(getCurrentUser(auth).getId()).stream()
                .map(com.attt.incident.dto.IncidentFollowUpResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<com.attt.incident.dto.IncidentFollowUpResponse> getFollowUpQueue(
            org.springframework.data.domain.Pageable pageable, Authentication auth) {
        if (!isPrivileged(auth)) throw new AccessDeniedException("Chỉ quản lý được xem hàng hậu kiểm");
        return followUpRepository.findByCompletedAtIsNullOrderByDueAtAscIdAsc(pageable)
                .map(com.attt.incident.dto.IncidentFollowUpResponse::from);
    }

    @Transactional
    public com.attt.incident.dto.IncidentFollowUpResponse completeFollowUp(Long id, Long followUpId, String note, Authentication auth) {
        Incident incident = getIncidentForUpdate(id);
        IncidentFollowUp task = findFollowUp(id, followUpId);
        User actor = getCurrentUser(auth);
        if (!IncidentAccess.isUser(task.getOwner(), actor) && !isPrivileged(auth)) {
            throw new AccessDeniedException("Bạn không phụ trách nhiệm vụ hậu kiểm này");
        }
        requirePendingFollowUp(task);
        task.setCompletedAt(IncidentTime.now());
        task.setCompletionNote(note.strip());
        auditService.append(incident, actor, "FOLLOW_UP_COMPLETED", String.valueOf(followUpId), null, note);
        notifyDetailChangeAfterCommit(incident);
        return com.attt.incident.dto.IncidentFollowUpResponse.from(task);
    }

    @Transactional
    public com.attt.incident.dto.IncidentFollowUpResponse reassignFollowUp(Long id, Long followUpId,
            String username, Authentication auth) {
        if (!isPrivileged(auth)) throw new AccessDeniedException("Chỉ quản lý được phân công hậu kiểm");
        Incident incident = getIncidentForUpdate(id);
        IncidentFollowUp task = findFollowUp(id, followUpId);
        requirePendingFollowUp(task);
        User owner = activeFollowUpOwner(username);
        auditService.append(incident, getCurrentUser(auth), "FOLLOW_UP_REASSIGNED", task.getOwner().getUsername(),
                owner.getUsername(), "Bàn giao nhiệm vụ hậu kiểm #" + followUpId);
        task.setOwner(owner);
        notifyDetailChangeAfterCommit(incident);
        return com.attt.incident.dto.IncidentFollowUpResponse.from(task);
    }

    private IncidentFollowUp findFollowUp(Long id, Long followUpId) {
        return followUpRepository.findByIdAndIncidentId(followUpId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhiệm vụ hậu kiểm"));
    }

    private void requirePendingFollowUp(IncidentFollowUp task) {
        if (task.getCompletedAt() != null) throw new BadRequestException("Nhiệm vụ đã được hoàn tất");
    }

    private com.attt.incident.dto.TaskResponse taskResponse(IncidentTask task) {
        return com.attt.incident.dto.TaskResponse.builder()
                .id(task.getId())
                .taskName(task.getTaskName())
                .required(task.isRequired())
                .isCompleted(task.isCompleted())
                .waiverReason(task.getWaiverReason())
                .completedAt(IncidentTime.offset(task.getCompletedAt()))
                .completedByUsername(task.getCompletedBy() != null ? task.getCompletedBy().getUsername() : null)
                .completedByFullName(task.getCompletedBy() != null ? task.getCompletedBy().getFullName() : null)
                .build();
    }

    private void checkViewPermission(Incident incident, Authentication auth) {
        User actor = getCurrentUser(auth);
        if (!IncidentAccess.canView(incident, auth, actor) && !escalationService.canViewEscalation(incident, actor)) {
            throw new AccessDeniedException("Bạn không có quyền xem sự cố này");
        }
    }

    private boolean canManageIncident(Incident incident, Authentication auth) {
        User current = getCurrentUser(auth);
        return isPrivileged(auth)
                || (hasRole(auth, RoleName.ANALYST)
                && incident.getAssignedTo() != null
                && incident.getAssignedTo().getId().equals(current.getId()));
    }

    private IncidentResponse toResponse(Incident incident, Authentication auth, boolean includeIocCorrelation) {
        return toResponse(incident, auth, includeIocCorrelation, getCurrentUser(auth));
    }

    private IncidentResponse toResponse(Incident incident, Authentication auth, boolean includeIocCorrelation, User actor) {
        boolean technical = IncidentAccess.technical(incident, auth, actor);
        boolean intake = IncidentAccess.intake(incident, auth, actor);
        boolean escalationParticipant = technical || IncidentAccess.isUser(incident.getServiceOwner(), actor)
                || escalationService.canViewEscalation(incident, actor);
        int riskScore = technical || intake ? calculateRiskScore(incident) : 0;
        User reporter = incident.getReportedBy();
        User assignee = incident.getAssignedTo();
        boolean showReporter = technical || intake || IncidentAccess.isUser(reporter, actor);
        return IncidentResponse.builder()
                .id(incident.getId())
                .version(incident.getVersion())
                .incidentCode(incident.getIncidentCode())
                .title(technical ? incident.getTitle()
                        : Objects.toString(incident.getReportedTitle(), incident.getIncidentCode()))
                .description(technical ? incident.getDescription() : incident.getReportedDescription())
                .affectedSystem(technical || intake || IncidentAccess.isUser(incident.getServiceOwner(), actor)
                        ? incident.getAffectedSystem() : null)
                .categoryName(incident.getCategory() != null ? incident.getCategory().getName() : null)
                .categoryId(incident.getCategory() != null ? incident.getCategory().getId() : null)
                .severity(incident.getSeverity())
                .reportedSeverity(incident.getReportedSeverity())
                .serviceOwnerUsername(incident.getServiceOwner() != null && (technical || IncidentAccess.isUser(incident.getServiceOwner(), actor))
                        ? incident.getServiceOwner().getUsername() : null)
                .recoveryVerifiedAt(IncidentTime.offset(incident.getRecoveryVerifiedAt()))
                .escalatedAt(escalationParticipant ? IncidentTime.offset(incident.getEscalatedAt()) : null)
                .escalationAcknowledgedAt(escalationParticipant ? IncidentTime.offset(incident.getEscalationAcknowledgedAt()) : null)
                .needsHandover(technical && assignee != null && !assignee.isEnabled() && incident.getStatus() != IncidentStatus.CLOSED)
                .intakeAccessible(intake)
                .triagedAt(IncidentTime.offset(incident.getTriagedAt()))
                .cycleNumber(incident.getCycleNumber())
                .cycleStartedAt(IncidentTime.offset(incident.getCycleStartedAt()))
                .duplicate(incident.getDuplicateOf() != null)
                .duplicateOfId(incident.getDuplicateOf() != null
                        && IncidentAccess.canView(incident.getDuplicateOf(), auth, actor)
                        && (technical || intake)
                        ? incident.getDuplicateOf().getId() : null)
                .status(incident.getStatus())
                .reportedByUsername(reporter != null && showReporter ? reporter.getUsername() : null)
                .reportedByFullName(reporter != null && showReporter ? reporter.getFullName() : null)
                .assignedToUsername(assignee != null && (technical || intake) ? assignee.getUsername() : null)
                .assignedToFullName(assignee != null && (technical || intake) ? assignee.getFullName() : null)
                .detectedAt(IncidentTime.offset(incident.getDetectedAt()))
                .ackDueAt(IncidentTime.offset(incident.getAckDueAt()))
                .acknowledgedAt(IncidentTime.offset(incident.getAcknowledgedAt()))
                .resolveDueAt(IncidentTime.offset(incident.getResolveDueAt()))
                .resolvedAt(IncidentTime.offset(incident.getResolvedAt()))
                .closedAt(IncidentTime.offset(incident.getClosedAt()))
                .resolutionType(incident.getResolutionType())
                .riskScore(riskScore)
                .riskLevel(getRiskLevel(riskScore))
                .createdAt(IncidentTime.offset(incident.getCreatedAt()))
                .updatedAt(IncidentTime.offset(incident.getUpdatedAt()))
                .iocs(technical && incident.getIocs() != null ? incident.getIocs().stream()
                        .filter(ioc -> ioc.getStatus() != com.attt.incident.entity.IoCStatus.REMOVED)
                        .map(ioc -> {
                            java.util.List<String> correlated = includeIocCorrelation && incident.getId() != null
                                    ? iocRepository.findCorrelatedIncidentCodes(ioc.getType(), ioc.getValue(), incident.getId(),
                                            isPrivileged(auth), actor.getId())
                                    : java.util.Collections.emptyList();
                            return com.attt.incident.dto.IoCResponse.builder()
                                    .id(ioc.getId())
                                    .type(ioc.getType())
                                    .value(ioc.getValue())
                                    .description(ioc.getDescription())
                                    .createdAt(IncidentTime.offset(ioc.getCreatedAt()))
                                    .correlatedIncidentCodes(correlated != null ? correlated : java.util.Collections.emptyList())
                                    .build();
                        })
                        .collect(java.util.stream.Collectors.toList()) : java.util.Collections.emptyList())
                .tasks(technical && incident.getTasks() != null ? incident.getTasks().stream()
                        .map(this::taskResponse)
                        .collect(java.util.stream.Collectors.toList()) : java.util.Collections.emptyList())
                .build();
    }

    /** Điểm ưu tiên 0-100, giúp SOC sắp xếp thứ tự xử lý thay vì chỉ nhìn severity. */
    private int calculateRiskScore(Incident incident) {
        int score = switch (incident.getSeverity()) {
            case LOW -> 10;
            case MEDIUM -> 25;
            case HIGH -> 50;
            case CRITICAL -> 75;
        };
        long activeIocs = incident.getIocs().stream()
                .filter(ioc -> ioc.getStatus() != com.attt.incident.entity.IoCStatus.REMOVED)
                .count();
        score += Math.min(15, (int) activeIocs * 5);
        String affectedSystem = incident.getAffectedSystem() == null ? "" : incident.getAffectedSystem().toLowerCase();
        if (affectedSystem.contains("core") || affectedSystem.contains("database") || affectedSystem.contains("payment") || affectedSystem.contains("production")) score += 15;
        LocalDateTime now = IncidentTime.now();
        if (incident.getStatus() == IncidentStatus.NEW && incident.getAcknowledgedAt() == null
                && incident.getAckDueAt() != null && !incident.getAckDueAt().isAfter(now)) score += 10;
        if (incident.getStatus() != IncidentStatus.RESOLVED && incident.getStatus() != IncidentStatus.CLOSED
                && incident.getResolveDueAt() != null && !incident.getResolveDueAt().isAfter(now)) score += 20;
        return Math.min(100, score);
    }

    private String getRiskLevel(int score) {
        if (score >= 75) return "CRITICAL";
        if (score >= 50) return "HIGH";
        if (score >= 25) return "MEDIUM";
        return "LOW";
    }

    /** Tự tạo checklist ứng phó tối thiểu theo loại sự cố SOC. */
    private void createPlaybookTasks(Incident incident) {
        String category = incident.getCategory() == null ? "" : incident.getCategory().getName().toLowerCase(java.util.Locale.ROOT);
        java.util.List<String> tasks = new java.util.ArrayList<>();
        if (category.contains("phishing")) {
            tasks = java.util.List.of(
                    "Cô lập email nghi ngờ",
                    "Block sender/domain",
                    "Reset mật khẩu tài khoản bị ảnh hưởng",
                    "Kiểm tra mailbox rules"
            );
        } else if (category.contains("mã độc") || category.contains("malware")) {
            tasks = java.util.List.of(
                    "Cô lập thiết bị bị ảnh hưởng",
                    "Quét EDR/antivirus",
                    "Thu thập hash mẫu độc hại",
                    "Kiểm tra lateral movement"
            );
        } else if (category.contains("rò rỉ dữ liệu") || category.contains("data leak")) {
            tasks = java.util.List.of(
                    "Khoanh vùng dữ liệu có nguy cơ lộ lọt",
                    "Vô hiệu hóa tài khoản liên quan",
                    "Đánh giá phạm vi ảnh hưởng",
                    "Thông báo Manager và lập báo cáo"
            );
        } else if (category.contains("truy cập trái phép")) {
            tasks = java.util.List.of(
                    "Vô hiệu hóa phiên đăng nhập đáng ngờ",
                    "Reset thông tin xác thực",
                    "Rà soát access log",
                    "Kiểm tra thay đổi cấu hình"
            );
        } else if (category.contains("tấn công mạng") || category.contains("network")) {
            tasks = java.util.List.of(
                    "Phân tích lưu lượng bất thường trên Firewall/IDS",
                    "Block IP/dải mạng tấn công tại biên mạng",
                    "Kích hoạt cơ chế chống DDoS / Rate Limiting",
                    "Thu thập gói tin (PCAP) phục vụ điều tra"
            );
        } else if (category.contains("lỗi hệ thống") || category.contains("phần mềm") || category.contains("hệ thống")) {
            tasks = java.util.List.of(
                    "Kiểm tra tình trạng dịch vụ và tài nguyên máy chủ",
                    "Rà soát application log và database connection",
                    "Thực hiện phương án dự phòng / rollback nếu cần",
                    "Xác nhận dịch vụ ổn định và ghi nhận nguyên nhân gốc (RCA)"
            );
        }
        for (IncidentTask existing : incident.getTasks()) {
            if (existing.isRequired()) existing.setRequired(tasks.contains(existing.getTaskName()));
        }
        for (String taskName : tasks) {
            IncidentTask existing = incident.getTasks().stream()
                    .filter(task -> task.getTaskName().equals(taskName)).findFirst().orElse(null);
            if (existing != null) {
                existing.setRequired(true);
                continue;
            }
            IncidentTask toSave = IncidentTask.builder().incident(incident).taskName(taskName).required(true).build();
            IncidentTask savedTask = taskRepository.save(toSave);
            incident.getTasks().add(savedTask != null ? savedTask : toSave);
        }
    }

    private String generateIncidentCode() {
        String year = String.valueOf(Year.now(IncidentTime.ZONE).getValue());
        return "INC-" + year + "-" + String.format("%06d", incidentRepository.nextIncidentCodeSequence());
    }

    private void notifyDetailChangeAfterCommit(Incident incident) {
        String code = incident.getIncidentCode();
        String reporter = incident.getReportedBy() != null ? incident.getReportedBy().getUsername() : null;
        String assignee = incident.getAssignedTo() != null ? incident.getAssignedTo().getUsername() : null;
        String owner = incident.getServiceOwner() != null ? incident.getServiceOwner().getUsername() : null;
        afterCommit(() -> {
            wsNotificationService.notifyIncidentUpdate(code, reporter, assignee);
            if (owner != null && !owner.equals(reporter) && !owner.equals(assignee)) {
                wsNotificationService.invalidateIncidentView(owner);
            }
        });
    }

    private void afterCommit(Runnable action) {
        if (!org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            runPostCommitAction(action);
            return;
        }
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        runPostCommitAction(action);
                    }
                });
    }

    private void runPostCommitAction(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            log.error("Tác vụ thông báo sau commit thất bại; dữ liệu nghiệp vụ đã được lưu", ex);
        }
    }

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Người dùng không hợp lệ"));
    }

    private void enforceStatusChangePermission(Incident incident, IncidentStatus newStatus, Authentication auth) {
        if ((newStatus == IncidentStatus.CLOSED || newStatus == IncidentStatus.REOPENED) && !isPrivileged(auth)) {
            throw new AccessDeniedException(
                    "Chỉ ADMIN hoặc MANAGER được đóng hoặc mở lại sự cố");
        }
        if (isPrivileged(auth)) {
            return;
        }
        if (IncidentAccess.intake(incident, auth, getCurrentUser(auth))
                && incident.getStatus() == IncidentStatus.NEW && newStatus == IncidentStatus.TRIAGE) {
            return;
        }
        if (hasRole(auth, RoleName.ANALYST)
                && newStatus != IncidentStatus.TRIAGE
                && incident.getStatus() != IncidentStatus.RESOLVED
                && incident.getAssignedTo() != null
                && incident.getAssignedTo().getId().equals(getCurrentUser(auth).getId())) {
            return;
        }
        throw new AccessDeniedException("Bạn không có quyền cập nhật trạng thái sự cố này");
    }

    private boolean isPrivileged(Authentication auth) {
        return hasRole(auth, RoleName.ADMIN) || hasRole(auth, RoleName.MANAGER);
    }

    private boolean hasRole(Authentication auth, RoleName role) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_" + role.name()));
    }

    private boolean hasRole(User user, RoleName role) {
        return user.getRoles().stream().anyMatch(userRole -> userRole.getName() == role);
    }
}
