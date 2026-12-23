package com.clientflow.crm.service;

import com.clientflow.crm.entity.Lead.LeadStatus;
import com.clientflow.crm.repository.LeadRepository;
import com.clientflow.crm.repository.LeadRepository.StatusSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportsServiceTest {

    @Mock
    private LeadRepository leadRepository;

    @InjectMocks
    private ReportsService reportsService;

    @Test
    void getReportDataUsesDatabaseAggregationAndComputesMetrics() {
        when(leadRepository.summarizeByStatus()).thenReturn(List.of(
                summary(LeadStatus.NEW, 2L, new BigDecimal("1500.00")),
                summary(LeadStatus.QUALIFIED, 1L, new BigDecimal("3500.00")),
                summary(LeadStatus.WON, 3L, new BigDecimal("9000.00")),
                summary(LeadStatus.LOST, 1L, new BigDecimal("1000.00"))
        ));

        ReportsService.ReportData report = reportsService.getReportData();

        verify(leadRepository).summarizeByStatus();
        verify(leadRepository, never()).findAll();

        assertThat(report.totalLeads()).isEqualTo(7L);
        assertThat(report.wonDeals()).isEqualTo(3L);
        assertThat(report.lostDeals()).isEqualTo(1L);
        assertThat(report.openPipelineValue()).isEqualByComparingTo("5000.00");
        assertThat(report.wonValue()).isEqualByComparingTo("9000.00");
        assertThat(report.winRate()).isCloseTo(75.0, within(0.001));
        assertThat(report.statusCounts().get(LeadStatus.CONTACTED)).isZero();
        assertThat(report.statusValues().get(LeadStatus.PROPOSAL)).isEqualByComparingTo("0");
    }

    @Test
    void getReportDataHandlesEmptySummaries() {
        when(leadRepository.summarizeByStatus()).thenReturn(List.of());

        ReportsService.ReportData report = reportsService.getReportData();

        assertThat(report.totalLeads()).isZero();
        assertThat(report.openPipelineValue()).isEqualByComparingTo("0");
        assertThat(report.wonValue()).isEqualByComparingTo("0");
        assertThat(report.winRate()).isZero();
        assertThat(report.statusCounts()).hasSize(LeadStatus.values().length);
    }

    private StatusSummary summary(LeadStatus status, long count, BigDecimal totalValue) {
        return new StatusSummary() {
            @Override
            public LeadStatus getStatus() {
                return status;
            }

            @Override
            public long getCount() {
                return count;
            }

            @Override
            public BigDecimal getTotalValue() {
                return totalValue;
            }
        };
    }
}
