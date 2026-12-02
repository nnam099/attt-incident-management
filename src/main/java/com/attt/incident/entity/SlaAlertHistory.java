package com.attt.incident.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sla_alert_history", uniqueConstraints = @UniqueConstraint(
        columnNames = {"incident_id", "cycle_number", "alert_type", "recipient_key"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SlaAlertHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @Column(name = "cycle_number", nullable = false)
    @Builder.Default
    private int cycleNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 30)
    private SlaAlertType alertType;

    @Column(name = "recipient_scope", nullable = false, length = 30)
    private String recipientScope;

    @Column(name = "recipient_key", nullable = false, length = 200)
    private String recipientKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = com.attt.incident.util.IncidentTime.now(); }
}
