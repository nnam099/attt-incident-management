package com.attt.incident.job;

import com.attt.incident.entity.Incident;
import com.attt.incident.entity.RoleName;
import com.attt.incident.entity.SlaAlertHistory;
import com.attt.incident.entity.SlaAlertType;
import com.attt.incident.entity.User;
import com.attt.incident.repository.IncidentRepository;
import com.attt.incident.repository.SlaAlertHistoryRepository;
import com.attt.incident.repository.UserRepository;
import com.attt.incident.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlaMonitorJob {

    private final IncidentRepository incidentRepository;
    private final SlaAlertHistoryRepository alertHistoryRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final com.attt.incident.service.IncidentEscalationService escalationService;

    // Quét mỗi 15 phút (900000 ms)
    @Scheduled(fixedRate = 900000)
    @Transactional
    public void scanAndAlertSla() {
        if (!emailService.isEnabled()) {
            log.debug("Bỏ qua quét gửi email SLA vì MAIL_ENABLED=false");
            return;
        }
        if (!alertHistoryRepository.acquireSchedulerLock()) {
            log.debug("Bỏ qua lượt quét SLA vì replica khác đang thực thi");
            return;
        }
        LocalDateTime now = com.attt.incident.util.IncidentTime.now();
        LocalDateTime threshold = now.plusHours(2);
        alert(incidentRepository.findAckApproachingSla(now, threshold), SlaAlertType.ACK_WARNING, false);
        alert(incidentRepository.findAckBreachedSla(now), SlaAlertType.ACK_BREACHED, true);
        alert(incidentRepository.findResolveApproachingSla(now, threshold), SlaAlertType.RESOLVE_WARNING, false);
        alert(incidentRepository.findResolveBreachedSla(now), SlaAlertType.RESOLVE_BREACHED, true);
        for (Incident incident : incidentRepository.findUnacknowledgedEscalations(now.minusMinutes(15))) {
            String code = incident.getIncidentCode();
            java.util.Map<String, Recipient> recipients = new java.util.LinkedHashMap<>();
            escalationService.recipients(incident.getAssignedTo(), incident.getServiceOwner())
                    .forEach(user -> addRecipient(recipients, user, "ESCALATED"));
            userRepository.findByRoleName(RoleName.MANAGER).forEach(user -> addRecipient(recipients, user, "ESCALATED"));
            recipients.values().forEach(recipient -> deliverOnce(incident, incident.getCycleNumber(),
                    SlaAlertType.CRITICAL_UNACKNOWLEDGED, recipient, "[CRITICAL] Chưa xác nhận " + code,
                    "Hồ sơ " + code + " vẫn chờ xác nhận xử lý trong hàng ca leo thang."));
        }
    }

    private void alert(List<Incident> incidents, SlaAlertType type, boolean escalate) {
        for (Incident incident : incidents) {
            boolean acknowledgement = type.name().startsWith("ACK_");
            int cycle = acknowledgement ? 1 : incident.getCycleNumber();
            if (cycle == 1 && alertHistoryRepository.existsLegacyAggregate(incident.getId(), type)) continue;
            LocalDateTime dueAt = acknowledgement ? incident.getAckDueAt() : incident.getResolveDueAt();
            String subject = "[SLA " + (escalate ? "QUÁ HẠN" : "SẮP HẾT HẠN") + "] " + incident.getIncidentCode();
            String body = "Sự cố " + incident.getIncidentCode() + " (" + incident.getTitle() + ") "
                    + (escalate ? "đã quá hạn" : "sắp đến hạn") + " vào "
                    + com.attt.incident.util.IncidentTime.offset(dueAt) + " (lượt " + cycle + ").";
            java.util.LinkedHashMap<String, Recipient> recipients = new java.util.LinkedHashMap<>();
            if (incident.getAssignedTo() != null) addRecipient(recipients, incident.getAssignedTo(), "OPERATIONAL");
            if (acknowledgement) userRepository.findByRoleName(RoleName.HELPDESK).stream()
                    .filter(user -> java.util.Objects.equals(user.getDepartment(), incident.getIntakeDepartment()))
                    .forEach(user -> addRecipient(recipients, user, "OPERATIONAL"));
            if (escalate) userRepository.findByRoleName(RoleName.MANAGER)
                    .forEach(user -> addRecipient(recipients, user, "ESCALATED"));

            recipients.values().forEach(recipient -> deliverOnce(
                    incident, cycle, type, recipient, subject, body));
        }
    }

    private void addRecipient(java.util.Map<String, Recipient> recipients, User user, String scope) {
        if (!user.isEnabled() || user.getEmail() == null || user.getEmail().isBlank()) return;
        String key = user.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        recipients.putIfAbsent(key, new Recipient(key, user.getEmail().trim(), scope));
    }

    private void deliverOnce(Incident incident, int cycle, SlaAlertType type, Recipient recipient,
                             String subject, String body) {
        if (alertHistoryRepository.existsByIncidentIdAndCycleNumberAndAlertTypeAndRecipientKey(
                incident.getId(), cycle, type, recipient.key())) return;
        try {
            boolean delivered = Boolean.TRUE.equals(
                    emailService.sendEmail(recipient.email(), subject, body).join());
            if (delivered) {
                alertHistoryRepository.save(SlaAlertHistory.builder()
                        .incident(incident)
                        .cycleNumber(cycle)
                        .alertType(type)
                        .recipientScope(recipient.scope())
                        .recipientKey(recipient.key())
                        .build());
            } else {
                log.warn("Chưa gửi được SLA alert {} cho {}; sẽ thử lại", type, recipient.email());
            }
        } catch (RuntimeException ex) {
            log.warn("Không thể gửi SLA alert cho {}", recipient.email(), ex);
        }
    }

    private record Recipient(String key, String email, String scope) {}
}
