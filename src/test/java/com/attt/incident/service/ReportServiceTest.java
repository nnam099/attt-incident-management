package com.attt.incident.service;

import com.attt.incident.entity.Incident;
import com.attt.incident.entity.IncidentCycle;
import com.attt.incident.entity.IncidentSeverity;
import com.attt.incident.entity.IncidentStatus;
import com.attt.incident.repository.IncidentRepository;
import com.attt.incident.repository.IncidentCycleRepository;
import com.attt.incident.util.IncidentTime;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceTest {
    private final IncidentCycleRepository cycles = mock(IncidentCycleRepository.class);
    private final com.attt.incident.repository.IncidentFollowUpRepository followUps =
            mock(com.attt.incident.repository.IncidentFollowUpRepository.class);

    @Test
    void emptyDashboardDoesNotClaimPerfectSlaCompliance() {
        IncidentRepository repository = emptyRepository();

        var dashboard = new ReportService(repository, cycles, followUps).getDashboardStats("month");

        assertThat(dashboard.getSlaComplianceRate()).isZero();
        assertThat(dashboard.getTotalOpenIncidents()).isZero();
    }

    @Test
    void averageResolutionTimeRetainsSubHourPrecision() {
        IncidentRepository repository = emptyRepository();
        LocalDateTime completedAt = IncidentTime.now().minusDays(1);
        IncidentCycle archived = IncidentCycle.builder()
                .severity(IncidentSeverity.HIGH)
                .startedAt(completedAt.minusMinutes(90))
                .resolvedAt(completedAt)
                .closedAt(completedAt.plusHours(2))
                .build();
        when(cycles.findCompletedInPeriod(any(), any())).thenReturn(List.of(archived));

        var dashboard = new ReportService(repository, cycles, followUps).getDashboardStats("week");

        assertThat(dashboard.getAverageResolutionTimeHoursBySeverity().get("HIGH"))
                .isEqualTo(1.5);
    }

    @Test
    void dashboardSummaryUsesOnlySelectedTimeFrame() {
        IncidentRepository repository = emptyRepository();
        Incident open = Incident.builder()
                .severity(IncidentSeverity.CRITICAL)
                .status(IncidentStatus.REOPENED)
                .createdAt(LocalDateTime.now().minusDays(2))
                .resolveDueAt(IncidentTime.now().plusHours(1))
                .build();
        when(repository.findIncidentsByTimeFrame(any(), any())).thenReturn(List.of(open));
        when(repository.countOpenIncidents()).thenReturn(2L);
        when(repository.countOpenOverdue(any())).thenReturn(1L);

        var dashboard = new ReportService(repository, cycles, followUps).getDashboardStats("week");

        assertThat(dashboard.getTotalOpenIncidents()).isEqualTo(2);
        assertThat(dashboard.getOverdueOpenIncidents()).isEqualTo(1);
        assertThat(dashboard.getReceivedInPeriodCount()).isEqualTo(1);
        assertThat(dashboard.getIncidentsByStatus()).containsEntry("REOPENED", 1L);
        assertThat(dashboard.getIncidentsBySeverity()).containsEntry("CRITICAL", 1L);
        assertThat(dashboard.getResolvePendingCount()).isEqualTo(1);
        assertThat(dashboard.getResolveOnTimeCount()).isZero();
    }

    @Test
    void pdfExportPreservesVietnameseText() throws Exception {
        IncidentRepository repository = emptyRepository();
        Incident incident = Incident.builder()
                .incidentCode("INC-2026-000001")
                .title("Phát hiện đăng nhập trái phép tại máy chủ")
                .severity(IncidentSeverity.HIGH)
                .status(IncidentStatus.NEW)
                .createdAt(LocalDateTime.of(2026, 10, 9, 10, 0))
                .build();
        when(repository.findAll()).thenReturn(List.of(incident));

        byte[] pdf = new ReportService(repository, cycles, followUps).exportToPdf();
        PdfReader reader = new PdfReader(pdf);
        try {
            String text = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertThat(text).contains("Báo cáo danh sách sự cố", "Mã sự cố", "Người xử lý",
                    "Phát hiện đăng nhập trái phép tại máy chủ");
        } finally {
            reader.close();
        }
    }

    private IncidentRepository emptyRepository() {
        IncidentRepository repository = mock(IncidentRepository.class);
        when(repository.countOpenBySeverity()).thenReturn(List.of());
        when(repository.countByStatus()).thenReturn(List.of());
        when(repository.countByCategory()).thenReturn(List.of());
        when(repository.findClosedIncidents()).thenReturn(List.of());
        when(repository.findIncidentsByTimeFrame(any(), any())).thenReturn(List.of());
        when(repository.findAll()).thenReturn(List.of());
        return repository;
    }
}
