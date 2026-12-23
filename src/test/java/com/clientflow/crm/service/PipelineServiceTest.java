package com.clientflow.crm.service;

import com.clientflow.crm.entity.Lead;
import com.clientflow.crm.entity.Lead.LeadStatus;
import com.clientflow.crm.repository.LeadRepository;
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
class PipelineServiceTest {

    @Mock
    private LeadRepository leadRepository;

    @InjectMocks
    private PipelineService pipelineService;

    @Test
    void getPipelineDataGroupsLeadsCalculatesValuesAndWinRate() {
        Lead open1 = lead(LeadStatus.NEW, new BigDecimal("1000.00"));
        Lead open2 = lead(LeadStatus.PROPOSAL, null);
        Lead won = lead(LeadStatus.WON, new BigDecimal("5000.00"));
        Lead lost = lead(LeadStatus.LOST, new BigDecimal("2000.00"));

        when(leadRepository.findAllByArchivedFalseOrderByCreatedAtDesc())
                .thenReturn(List.of(open1, open2, won, lost));

        PipelineService.PipelineData data = pipelineService.getPipelineData();

        verify(leadRepository).findAllByArchivedFalseOrderByCreatedAtDesc();
        verify(leadRepository, never()).findAll();

        assertThat(data.totalLeads()).isEqualTo(4L);
        assertThat(data.openLeads()).containsExactly(open1, open2);
        assertThat(data.openValue()).isEqualByComparingTo("1000.00");
        assertThat(data.wonValue()).isEqualByComparingTo("5000.00");
        assertThat(data.counts().get(LeadStatus.NEW)).isEqualTo(1L);
        assertThat(data.counts().get(LeadStatus.QUALIFIED)).isEqualTo(0L);
        assertThat(data.stageValues().get(LeadStatus.PROPOSAL)).isEqualByComparingTo("0");
        assertThat(data.winRate()).isCloseTo(50.0, within(0.001));
    }

    @Test
    void getPipelineDataHandlesNoClosedDeals() {
        when(leadRepository.findAllByArchivedFalseOrderByCreatedAtDesc())
                .thenReturn(List.of());

        PipelineService.PipelineData data = pipelineService.getPipelineData();

        assertThat(data.totalLeads()).isZero();
        assertThat(data.openValue()).isEqualByComparingTo("0");
        assertThat(data.wonValue()).isEqualByComparingTo("0");
        assertThat(data.winRate()).isZero();
    }

    private Lead lead(LeadStatus status, BigDecimal value) {
        Lead lead = new Lead();
        lead.setStatus(status);
        lead.setEstimatedValue(value);
        return lead;
    }
}
