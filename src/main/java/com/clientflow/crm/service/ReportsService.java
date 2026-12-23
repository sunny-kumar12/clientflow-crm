
package com.clientflow.crm.service;

import com.clientflow.crm.entity.Lead.LeadStatus;
import com.clientflow.crm.repository.LeadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

@Service
public class ReportsService {

    private final LeadRepository leadRepository;

    public ReportsService(LeadRepository leadRepository) {
        this.leadRepository = leadRepository;
    }

    @Transactional(readOnly = true)
    public ReportData getReportData() {

        Map<LeadStatus, Long> statusCounts =
                new EnumMap<>(LeadStatus.class);

        Map<LeadStatus, BigDecimal> statusValues =
                new EnumMap<>(LeadStatus.class);

        for (LeadStatus status : LeadStatus.values()) {
            statusCounts.put(status, 0L);
            statusValues.put(status, BigDecimal.ZERO);
        }

        for (LeadRepository.StatusSummary summary : leadRepository.summarizeByStatus()) {
            LeadStatus status = summary.getStatus();
            if (status == null) {
                continue;
            }
            statusCounts.put(status, summary.getCount());
            statusValues.put(
                    status,
                    summary.getTotalValue() == null
                            ? BigDecimal.ZERO
                            : summary.getTotalValue()
            );
        }

        long totalLeads = 0L;
        BigDecimal openPipelineValue = BigDecimal.ZERO;

        for (LeadStatus status : LeadStatus.values()) {
            totalLeads += statusCounts.get(status);
            if (status != LeadStatus.WON && status != LeadStatus.LOST) {
                openPipelineValue = openPipelineValue.add(statusValues.get(status));
            }
        }

        long wonDeals = statusCounts.get(LeadStatus.WON);
        long lostDeals = statusCounts.get(LeadStatus.LOST);
        long closedDeals = wonDeals + lostDeals;

        BigDecimal wonValue = statusValues.get(LeadStatus.WON);

        double winRate = closedDeals == 0
                ? 0.0
                : wonDeals * 100.0 / closedDeals;

        return new ReportData(
                totalLeads,
                wonDeals,
                lostDeals,
                openPipelineValue,
                wonValue,
                winRate,
                statusCounts,
                statusValues
        );
    }

    public record ReportData(
            long totalLeads,
            long wonDeals,
            long lostDeals,
            BigDecimal openPipelineValue,
            BigDecimal wonValue,
            double winRate,
            Map<LeadStatus, Long> statusCounts,
            Map<LeadStatus, BigDecimal> statusValues
    ) {
    }
}
