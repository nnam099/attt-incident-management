package com.attt.incident.controller;

import com.attt.incident.dto.AssignRequest;
import com.attt.incident.dto.IncidentCreateRequest;
import com.attt.incident.dto.IncidentResponse;
import com.attt.incident.dto.PageResponse;
import com.attt.incident.dto.StatusUpdateRequest;
import com.attt.incident.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @PostMapping
    public ResponseEntity<IncidentResponse> createIncident(
            @Valid @RequestBody IncidentCreateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.createIncident(request, authentication));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getIncident(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.getIncident(id, authentication));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<IncidentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.changeStatus(id, request, authentication));
    }

    @PatchMapping("/{id}/assign")
    public ResponseEntity<IncidentResponse> assignIncident(
            @PathVariable Long id,
            @Valid @RequestBody AssignRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.assignIncident(id, request, authentication));
    }

    @PatchMapping("/{id}/triage")
    public IncidentResponse triageIncident(@PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.IncidentTriageRequest request,
            Authentication authentication) {
        return incidentService.triageIncident(id, request, authentication);
    }

    @PatchMapping("/{id}/severity")
    public IncidentResponse changeSeverity(@PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.IncidentSeverityRequest request, Authentication authentication) {
        return incidentService.changeSeverity(id, request, authentication);
    }

    @PostMapping("/{id}/escalation/acknowledge")
    public IncidentResponse acknowledgeEscalation(@PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.ActionNoteRequest request, Authentication authentication) {
        return incidentService.acknowledgeEscalation(id, request.note(), authentication);
    }

    @PostMapping("/{id}/recovery/verify")
    public IncidentResponse verifyRecovery(@PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.ActionNoteRequest request, Authentication authentication) {
        return incidentService.verifyRecovery(id, request.note(), authentication);
    }
    @GetMapping
    public ResponseEntity<PageResponse<IncidentResponse>> getIncidents(
            @RequestParam(required = false) com.attt.incident.entity.IncidentStatus status,
            @RequestParam(required = false) com.attt.incident.entity.IncidentSeverity severity,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) com.attt.incident.entity.IncidentMineScope mine,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean overdue,
            @RequestParam(defaultValue = "false") boolean handover,
            org.springframework.data.domain.Pageable pageable,
            Authentication authentication) {
        return ResponseEntity.ok(PageResponse.from(incidentService.getIncidents(
                status, severity, assigneeId, mine, q, overdue, handover, pageable, authentication)));
    }

    @GetMapping("/{id}/logs")
    public ResponseEntity<java.util.List<com.attt.incident.dto.LogResponse>> getIncidentLogs(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.getIncidentLogs(id, authentication));
    }

    @GetMapping("/{id}/audit-integrity")
    public ResponseEntity<com.attt.incident.dto.AuditIntegrityResponse> verifyAuditIntegrity(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.verifyAuditIntegrity(id, authentication));
    }

    @PutMapping("/{id}")
    public ResponseEntity<IncidentResponse> updateIncident(
            @PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.IncidentUpdateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.updateIncident(id, request, authentication));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<com.attt.incident.dto.LogResponse> addComment(
            @PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.CommentRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.addComment(id, request, authentication));
    }
    @PostMapping("/{id}/iocs")
    public ResponseEntity<com.attt.incident.dto.IoCResponse> addIoC(
            @PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.IoCRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.addIoC(id, request, authentication));
    }

    @DeleteMapping("/{id}/iocs/{iocId}")
    public ResponseEntity<Void> deleteIoC(
            @PathVariable Long id,
            @PathVariable Long iocId,
            Authentication authentication) {
        incidentService.deleteIoC(id, iocId, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/tasks")
    public ResponseEntity<com.attt.incident.dto.TaskResponse> addTask(
            @PathVariable Long id,
            @Valid @RequestBody com.attt.incident.dto.TaskRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.addTask(id, request, authentication));
    }

    @PatchMapping("/{id}/tasks/{taskId}/toggle")
    public ResponseEntity<com.attt.incident.dto.TaskResponse> toggleTask(
            @PathVariable Long id,
            @PathVariable Long taskId,
            Authentication authentication) {
        return ResponseEntity.ok(incidentService.toggleTask(id, taskId, authentication));
    }

    @PostMapping("/{id}/tasks/{taskId}/waive")
    public com.attt.incident.dto.TaskResponse waiveTask(@PathVariable Long id, @PathVariable Long taskId,
            @Valid @RequestBody com.attt.incident.dto.ActionNoteRequest request, Authentication auth) {
        return incidentService.waiveTask(id, taskId, request.note(), auth);
    }

    @GetMapping("/{id}/follow-ups")
    public java.util.List<com.attt.incident.dto.IncidentFollowUpResponse> followUps(@PathVariable Long id, Authentication auth) {
        return incidentService.getFollowUps(id, auth);
    }

    @GetMapping("/my-follow-ups")
    public java.util.List<com.attt.incident.dto.IncidentFollowUpResponse> myFollowUps(Authentication auth) {
        return incidentService.getMyFollowUps(auth);
    }

    @GetMapping("/follow-ups/queue")
    public PageResponse<com.attt.incident.dto.IncidentFollowUpResponse> followUpQueue(
            org.springframework.data.domain.Pageable pageable, Authentication auth) {
        return PageResponse.from(incidentService.getFollowUpQueue(pageable, auth));
    }

    @PostMapping("/{id}/follow-ups/{followUpId}/complete")
    public com.attt.incident.dto.IncidentFollowUpResponse completeFollowUp(@PathVariable Long id, @PathVariable Long followUpId,
            @Valid @RequestBody com.attt.incident.dto.ActionNoteRequest request, Authentication auth) {
        return incidentService.completeFollowUp(id, followUpId, request.note(), auth);
    }

    @PatchMapping("/{id}/follow-ups/{followUpId}/owner")
    public com.attt.incident.dto.IncidentFollowUpResponse reassignFollowUp(@PathVariable Long id, @PathVariable Long followUpId,
            @Valid @RequestBody com.attt.incident.dto.FollowUpOwnerRequest request, Authentication auth) {
        return incidentService.reassignFollowUp(id, followUpId, request.username(), auth);
    }
}
