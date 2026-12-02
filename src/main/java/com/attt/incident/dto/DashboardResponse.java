package com.attt.incident.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class DashboardResponse {
    private long totalOpenIncidents;
    private long overdueOpenIncidents;
    private long handoverIncidents;
    private long receivedInPeriodCount;
    private long acknowledgedInPeriodSampleCount;
    private long technicalCompletionsInPeriodCount;
    private long resolutionSlaSampleCount;
    private long overdueFollowUpCount;
    private Map<String, Long> incidentsBySeverity;
    private Map<String, Long> incidentsByStatus;
    private Map<String, Long> incidentsByCategory;
    
    // Thống kê thời gian xử lý trung bình theo mức độ (đơn vị: giờ)
    private Map<String, Double> averageResolutionTimeHoursBySeverity;
    private double averageMttaHours;
    private double averageMttrHours;
    
    // Thống kê số lượng sự cố theo ngày (cho biểu đồ đường)
    private Map<String, Long> incidentsByDate;

    // Tỷ lệ tuân thủ SLA (Phần trăm sự cố giải quyết đúng hạn)
    private double slaComplianceRate;

    // Thống kê loại kết luận (TRUE_POSITIVE, FALSE_POSITIVE...)
    private Map<String, Long> resolutionTypeBreakdown;

    // MTTA/MTTR đang đúng hạn hoặc quá hạn, phân rã theo severity, analyst, category.
    private long ackOnTimeCount;
    private long ackPendingCount;
    private long ackOverdueCount;
    private long resolveOnTimeCount;
    private long resolvePendingCount;
    private long resolveOverdueCount;
    private Map<String, Map<String, Long>> slaBySeverity;
    private Map<String, Map<String, Long>> slaByAnalyst;
    private Map<String, Map<String, Long>> slaByCategory;
}
