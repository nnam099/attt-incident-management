package com.attt.incident.entity;

import com.attt.incident.security.EncryptedStringConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "incidents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private long version = 0L;

    // Mã sự cố hiển thị, vd: INC-2026-0001
    @Column(name = "incident_code", nullable = false, unique = true, length = 30)
    private String incidentCode;

    @Column(nullable = false, length = 255)
    private String title;

    // Mô tả chi tiết - có thể chứa thông tin nhạy cảm -> mã hóa khi lưu DB
    @Convert(converter = EncryptedStringConverter.class)
    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "reported_title", length = 255)
    private String reportedTitle;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "reported_description", columnDefinition = "TEXT")
    private String reportedDescription;

    @Column(name = "intake_department", length = 100)
    private String intakeDepartment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_owner_id")
    private User serviceOwner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "recovery_verified_at")
    private LocalDateTime recoveryVerifiedAt;

    @Column(name = "escalated_at")
    private LocalDateTime escalatedAt;

    @Column(name = "escalation_acknowledged_at")
    private LocalDateTime escalationAcknowledgedAt;

    @Column(name = "affected_system", length = 255)
    private String affectedSystem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private IncidentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "reported_severity", length = 20)
    private IncidentSeverity reportedSeverity;

    @Column(name = "triaged_at")
    private LocalDateTime triagedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "duplicate_of_id")
    private Incident duplicateOf;

    @Column(name = "cycle_number", nullable = false)
    @Builder.Default
    private int cycleNumber = 1;

    @Column(name = "cycle_started_at", nullable = false)
    private LocalDateTime cycleStartedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private IncidentStatus status = IncidentStatus.NEW;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_by")
    private User reportedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "detected_at")
    private LocalDateTime detectedAt;

    @Column(name = "ack_due_at")
    private LocalDateTime ackDueAt;

    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;

    @Column(name = "resolve_due_at")
    private LocalDateTime resolveDueAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "resolution_type", length = 30)
    private ResolutionType resolutionType;

    @Column(name = "sla_warning_sent", nullable = false)
    @Builder.Default
    private boolean slaWarningSent = false;

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<IncidentLog> logs = new ArrayList<>();

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<IncidentAttachment> attachments = new ArrayList<>();

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<IoC> iocs = new ArrayList<>();

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<IncidentTask> tasks = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = com.attt.incident.util.IncidentTime.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.cycleStartedAt == null) this.cycleStartedAt = this.createdAt;
        if (this.updatedAt == null) this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = com.attt.incident.util.IncidentTime.now();
    }
}
