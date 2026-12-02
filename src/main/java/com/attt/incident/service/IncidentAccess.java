package com.attt.incident.service;

import com.attt.incident.entity.Incident;
import com.attt.incident.entity.IncidentStatus;
import com.attt.incident.entity.User;
import org.springframework.security.core.Authentication;

final class IncidentAccess {
    private IncidentAccess() {}

    static boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    static boolean manager(Authentication auth) {
        return hasRole(auth, "ADMIN") || hasRole(auth, "MANAGER");
    }

    static boolean intake(Incident incident, Authentication auth, User actor) {
        return hasRole(auth, "HELPDESK") && isIntake(incident.getStatus())
                && java.util.Objects.equals(incident.getIntakeDepartment(), actor.getDepartment());
    }

    static boolean isIntake(IncidentStatus status) {
        return status == IncidentStatus.NEW || status == IncidentStatus.TRIAGE;
    }

    static boolean assigned(Incident incident, Authentication auth, User actor) {
        return hasRole(auth, "ANALYST") && isUser(incident.getAssignedTo(), actor);
    }

    static boolean technical(Incident incident, Authentication auth, User actor) {
        return manager(auth) || assigned(incident, auth, actor);
    }

    static boolean canView(Incident incident, Authentication auth, User actor) {
        return technical(incident, auth, actor) || intake(incident, auth, actor)
                || isUser(incident.getReportedBy(), actor) || isUser(incident.getServiceOwner(), actor);
    }

    static boolean isUser(User participant, User actor) {
        return participant != null && participant.getId().equals(actor.getId());
    }
}
