package com.attt.incident.service;

import com.attt.incident.dto.DashboardResponse;
import com.attt.incident.entity.Incident;
import com.attt.incident.entity.IncidentSeverity;
import com.attt.incident.entity.ResolutionType;
import com.attt.incident.repository.IncidentCycleRepository;
import com.attt.incident.repository.IncidentRepository;
import com.attt.incident.util.IncidentTime;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.BaseFont;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final IncidentRepository incidentRepository;
    private final IncidentCycleRepository cycleRepository;
    private final com.attt.incident.repository.IncidentFollowUpRepository followUpRepository;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public DashboardResponse getDashboardStats(String timeFrame) {
        LocalDateTime endDate = IncidentTime.now();
        LocalDateTime startDate = switch (timeFrame.toLowerCase(java.util.Locale.ROOT)) {
            case "week" -> endDate.minusDays(7);
            case "month" -> endDate.minusDays(30);
            case "year" -> endDate.minusDays(365);
            default -> throw new com.attt.incident.exception.BadRequestException(
                    "timeFrame chỉ chấp nhận week, month hoặc year");
        };
        List<Incident> incidents = incidentRepository.findIncidentsByTimeFrame(startDate, endDate);

        Map<String, Long> bySeverity = incidents.stream()
                .filter(incident -> incident.getStatus() != com.attt.incident.entity.IncidentStatus.CLOSED)
                .collect(Collectors.groupingBy(incident -> incident.getSeverity().name(), Collectors.counting()));
        Map<String, Long> byStatus = incidents.stream()
                .collect(Collectors.groupingBy(incident -> incident.getStatus().name(), Collectors.counting()));
        Map<String, Long> byCategory = incidents.stream()
                .collect(Collectors.groupingBy(
                        incident -> incident.getCategory() == null ? "Khác" : incident.getCategory().getName(),
                        Collectors.counting()));

        var completed = new java.util.ArrayList<CompletedCycle>();
        incidentRepository.findCompletedInPeriod(startDate, endDate).forEach(i ->
                completed.add(new CompletedCycle(i.getCycleStartedAt(), i.getResolvedAt(), i.getClosedAt(),
                        i.getResolveDueAt(), i.getSeverity(), i.getResolutionType())));
        cycleRepository.findCompletedInPeriod(startDate, endDate).forEach(c ->
                completed.add(new CompletedCycle(c.getStartedAt(), c.getResolvedAt(), c.getClosedAt(),
                        c.getResolveDueAt(), c.getSeverity(), c.getResolutionType())));

        var resolved = completed.stream().filter(c -> inPeriod(c.resolvedAt(), startDate, endDate)
                && c.startedAt() != null && qualifiesForTechnicalMetrics(c.type())).toList();
        Map<String, Double> avgResolutionTime = resolved.stream().collect(Collectors.groupingBy(
                c -> c.severity().name(), Collectors.averagingDouble(c -> hoursBetween(c.startedAt(), c.resolvedAt()))));
        avgResolutionTime.replaceAll((severity, hours) -> rounded(hours));
        double averageMttrHours = rounded(resolved.stream()
                .mapToDouble(c -> hoursBetween(c.startedAt(), c.resolvedAt())).average().orElse(0));
        var acknowledged = incidents.stream().filter(i -> i.getAcknowledgedAt() != null).toList();
        double averageMttaHours = rounded(acknowledged.stream()
                .mapToDouble(i -> hoursBetween(i.getCreatedAt(), i.getAcknowledgedAt())).average().orElse(0));
        var slaSample = resolved.stream().filter(c -> c.resolveDueAt() != null).toList();
        double slaComplianceRate = rounded(slaSample.stream()
                .mapToInt(c -> c.resolvedAt().isAfter(c.resolveDueAt()) ? 0 : 100).average().orElse(0));

        Map<String, Long> resolutionBreakdown = completed.stream()
                .filter(c -> c.type() != null && inPeriod(c.closedAt(), startDate, endDate))
                .collect(Collectors.groupingBy(c -> c.type().name(), Collectors.counting()));
        Map<String, Long> byDate = incidents.stream().collect(Collectors.groupingBy(
                i -> i.getCreatedAt().format(DATE_FORMATTER), TreeMap::new, Collectors.counting()));

        Map<String, Map<String, Long>> slaBySeverity = new HashMap<>();
        Map<String, Map<String, Long>> slaByAnalyst = new HashMap<>();
        Map<String, Map<String, Long>> slaByCategory = new HashMap<>();
        long ackOnTime = 0, ackOverdue = 0, ackPending = 0;
        long resolveOnTime = 0, resolveOverdue = 0, resolvePending = 0;
        for (Incident incident : incidents) {
            LocalDateTime acknowledgement = incident.getAcknowledgedAt() != null
                    ? incident.getAcknowledgedAt() : incident.getClosedAt();
            SlaState ack = slaState(incident.getAckDueAt(), acknowledgement, endDate);
            SlaState resolution = incident.getStatus() == com.attt.incident.entity.IncidentStatus.CLOSED
                    && (incident.getResolvedAt() == null || !qualifiesForTechnicalMetrics(incident.getResolutionType()))
                    ? SlaState.NOT_APPLICABLE : slaState(incident.getResolveDueAt(), incident.getResolvedAt(), endDate);

            if (ack == SlaState.ON_TIME) ackOnTime++;
            if (ack == SlaState.OVERDUE) ackOverdue++;
            if (ack == SlaState.PENDING) ackPending++;
            if (resolution == SlaState.ON_TIME) resolveOnTime++;
            if (resolution == SlaState.OVERDUE) resolveOverdue++;
            if (resolution == SlaState.PENDING) resolvePending++;

            SlaState combined = ack.combine(resolution);
            if (combined != SlaState.NOT_APPLICABLE) {
                String analyst = incident.getAssignedTo() == null ? "UNASSIGNED" : incident.getAssignedTo().getUsername();
                String category = incident.getCategory() == null ? "Khác" : incident.getCategory().getName();
                addSlaMetric(slaBySeverity, incident.getSeverity().name(), combined);
                addSlaMetric(slaByAnalyst, analyst, combined);
                addSlaMetric(slaByCategory, category, combined);
            }
        }

        return DashboardResponse.builder()
                .totalOpenIncidents(incidentRepository.countOpenIncidents())
                .overdueOpenIncidents(incidentRepository.countOpenOverdue(endDate))
                .handoverIncidents(incidentRepository.countHandoverCases())
                .receivedInPeriodCount(incidents.size())
                .acknowledgedInPeriodSampleCount(acknowledged.size())
                .technicalCompletionsInPeriodCount(resolved.size())
                .resolutionSlaSampleCount(slaSample.size())
                .overdueFollowUpCount(followUpRepository.countByCompletedAtIsNullAndDueAtLessThanEqual(endDate))
                .incidentsBySeverity(bySeverity)
                .incidentsByStatus(byStatus)
                .incidentsByCategory(byCategory)
                .averageResolutionTimeHoursBySeverity(avgResolutionTime)
                .averageMttaHours(averageMttaHours)
                .averageMttrHours(averageMttrHours)
                .incidentsByDate(byDate)
                .slaComplianceRate(slaComplianceRate)
                .resolutionTypeBreakdown(resolutionBreakdown)
                .ackOnTimeCount(ackOnTime).ackOverdueCount(ackOverdue).ackPendingCount(ackPending)
                .resolveOnTimeCount(resolveOnTime).resolveOverdueCount(resolveOverdue).resolvePendingCount(resolvePending)
                .slaBySeverity(slaBySeverity).slaByAnalyst(slaByAnalyst).slaByCategory(slaByCategory)
                .build();
    }

    private record CompletedCycle(LocalDateTime startedAt, LocalDateTime resolvedAt, LocalDateTime closedAt,
                                  LocalDateTime resolveDueAt, IncidentSeverity severity, ResolutionType type) {}

    private boolean inPeriod(LocalDateTime time, LocalDateTime start, LocalDateTime end) {
        return time != null && !time.isBefore(start) && !time.isAfter(end);
    }

    private boolean qualifiesForTechnicalMetrics(ResolutionType type) {
        return type == null || type == ResolutionType.TRUE_POSITIVE;
    }

    private double hoursBetween(LocalDateTime start, LocalDateTime end) {
        return Math.max(0, Duration.between(start, end).toSeconds() / 3600.0);
    }

    private double rounded(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private enum SlaState {
        NOT_APPLICABLE, ON_TIME, PENDING, OVERDUE;

        SlaState combine(SlaState other) {
            return ordinal() >= other.ordinal() ? this : other;
        }
    }

    private SlaState slaState(LocalDateTime due, LocalDateTime completed, LocalDateTime now) {
        if (due == null) return SlaState.NOT_APPLICABLE;
        if (completed != null) return completed.isAfter(due) ? SlaState.OVERDUE : SlaState.ON_TIME;
        return now.isBefore(due) ? SlaState.PENDING : SlaState.OVERDUE;
    }

    private void addSlaMetric(Map<String, Map<String, Long>> metrics, String key, SlaState state) {
        metrics.computeIfAbsent(key, ignored -> new HashMap<>()).merge(state.name(), 1L, Long::sum);
    }

    @Transactional(readOnly = true)
    public byte[] exportToExcel() {
        List<Incident> incidents = incidentRepository.findAll();
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Incidents");

            // Header
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Mã sự cố");
            headerRow.createCell(1).setCellValue("Tiêu đề");
            headerRow.createCell(2).setCellValue("Mức độ");
            headerRow.createCell(3).setCellValue("Trạng thái");
            headerRow.createCell(4).setCellValue("Người báo cáo");
            headerRow.createCell(5).setCellValue("Người xử lý");
            headerRow.createCell(6).setCellValue("Ngày tạo");
            headerRow.createCell(7).setCellValue("Ngày đóng");

            // Data
            int rowIdx = 1;
            for (Incident inc : incidents) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(inc.getIncidentCode());
                row.createCell(1).setCellValue(inc.getTitle());
                row.createCell(2).setCellValue(inc.getSeverity().name());
                row.createCell(3).setCellValue(inc.getStatus().name());
                row.createCell(4).setCellValue(inc.getReportedBy() != null ? inc.getReportedBy().getUsername() : "");
                row.createCell(5).setCellValue(inc.getAssignedTo() != null ? inc.getAssignedTo().getUsername() : "");
                row.createCell(6).setCellValue(inc.getCreatedAt() != null ? inc.getCreatedAt().format(DATETIME_FORMATTER) : "");
                row.createCell(7).setCellValue(inc.getClosedAt() != null ? inc.getClosedAt().format(DATETIME_FORMATTER) : "");
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Lỗi khi xuất file Excel", e);
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportToPdf() {
        List<Incident> incidents = incidentRepository.findAll();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(loadPdfFont("DejaVuSans-Bold.ttf"), 16);
            Font headerFont = new Font(loadPdfFont("DejaVuSans-Bold.ttf"), 9);
            Font bodyFont = new Font(loadPdfFont("DejaVuSans.ttf"), 8.5f);
            Paragraph title = new Paragraph("Báo cáo danh sách sự cố", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);
            table.setWidths(new float[] {1.5f, 2.7f, 1.1f, 1.3f, 1.5f, 1.5f, 1.2f});
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);
            table.setHeaderRows(1);

            String[] headers = {"Mã sự cố", "Tiêu đề", "Mức độ", "Trạng thái", "Người báo cáo", "Người xử lý", "Ngày tạo"};
            for (String header : headers) {
                PdfPCell cell = pdfCell(header, headerFont);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            for (Incident inc : incidents) {
                table.addCell(pdfCell(inc.getIncidentCode(), bodyFont));
                table.addCell(pdfCell(inc.getTitle(), bodyFont));
                table.addCell(pdfCell(inc.getSeverity().name(), bodyFont));
                table.addCell(pdfCell(inc.getStatus().name(), bodyFont));
                table.addCell(pdfCell(inc.getReportedBy() != null ? inc.getReportedBy().getUsername() : "", bodyFont));
                table.addCell(pdfCell(inc.getAssignedTo() != null ? inc.getAssignedTo().getUsername() : "", bodyFont));
                table.addCell(pdfCell(inc.getCreatedAt() != null ? inc.getCreatedAt().format(DATE_FORMATTER) : "", bodyFont));
            }

            document.add(table);
            document.close();
            
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Lỗi khi xuất file PDF", e);
        }
    }

    private BaseFont loadPdfFont(String fileName) throws Exception {
        try (InputStream fontFile = ReportService.class.getResourceAsStream("/fonts/" + fileName)) {
            if (fontFile == null) throw new IOException("Không tìm thấy font PDF: " + fileName);
            return BaseFont.createFont(fileName, BaseFont.IDENTITY_H, BaseFont.EMBEDDED,
                    true, fontFile.readAllBytes(), null);
        }
    }

    private PdfPCell pdfCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font));
        cell.setPadding(6f);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }
}
