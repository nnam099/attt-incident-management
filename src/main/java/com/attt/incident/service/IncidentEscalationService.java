package com.attt.incident.service;

import com.attt.incident.entity.RoleName;
import com.attt.incident.entity.User;
import com.attt.incident.entity.Incident;
import com.attt.incident.entity.IncidentStatus;
import com.attt.incident.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class IncidentEscalationService {
    private final UserRepository users;
    private final EmailService email;
    private final WebSocketNotificationService notifications;

    @Value("${app.incident.on-call-users:}")
    private String onCallUsers;

    boolean isOnCall(User user) {
        return user.isEnabled() && Arrays.stream(onCallUsers.split(","))
                .map(String::strip).anyMatch(user.getUsername()::equals);
    }

    boolean canViewEscalation(Incident incident, User user) {
        return incident.getEscalatedAt() != null && incident.getStatus() != IncidentStatus.CLOSED && isOnCall(user);
    }

    public Set<User> recipients(User assignee, User serviceOwner) {
        Set<User> recipients = new LinkedHashSet<>();
        Arrays.stream(onCallUsers.split(",")).map(String::strip).filter(name -> !name.isBlank())
                .map(users::findByUsername).flatMap(java.util.Optional::stream)
                .filter(User::isEnabled).filter(user -> user.getEmail() != null && !user.getEmail().isBlank())
                .forEach(recipients::add);
        if (recipients.isEmpty()) recipients.addAll(users.findByRoleName(RoleName.MANAGER));
        if (assignee != null && assignee.isEnabled()) recipients.add(assignee);
        if (serviceOwner != null && serviceOwner.isEnabled()) recipients.add(serviceOwner);
        return recipients;
    }

    void send(String code, User assignee, User serviceOwner) {
        String message = "Hồ sơ " + code + " cần phản hồi ngay. Mở hàng ca leo thang để xác nhận.";
        for (User recipient : recipients(assignee, serviceOwner)) {
            notifications.invalidateIncidentView(recipient.getUsername());
            notifications.notifyUser(recipient.getUsername(), message);
            if (recipient.getEmail() != null && !recipient.getEmail().isBlank()) {
                email.sendEmail(recipient.getEmail(), "[CRITICAL] " + code, message);
            }
        }
    }
}
