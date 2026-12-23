package com.clientflow.crm.service;

import com.clientflow.crm.dto.LeadForm;
import com.clientflow.crm.entity.Lead;
import com.clientflow.crm.entity.Lead.LeadStatus;
import com.clientflow.crm.repository.LeadRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeadServiceTest {

    @Mock
    private LeadRepository leadRepository;

    @InjectMocks
    private LeadService leadService;

    @Test
    void searchNormalizesBlankKeywordToNull() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Lead> page = new PageImpl<>(List.of());
        when(leadRepository.searchLeads(null, LeadStatus.QUALIFIED, pageable)).thenReturn(page);

        Page<Lead> result = leadService.search("   ", LeadStatus.QUALIFIED, pageable);

        assertThat(result).isSameAs(page);
        verify(leadRepository).searchLeads(null, LeadStatus.QUALIFIED, pageable);
    }

    @Test
    void findAllDelegatesToNonArchivedRepositoryQuery() {
        Lead lead = new Lead();
        lead.setName("Deal A");
        when(leadRepository.findAllByArchivedFalseOrderByCreatedAtDesc())
                .thenReturn(List.of(lead));

        assertThat(leadService.findAll()).containsExactly(lead);
        verify(leadRepository).findAllByArchivedFalseOrderByCreatedAtDesc();
        verify(leadRepository, never()).findAll();
    }

    @Test
    void createCleansFieldsAndSaves() {
        LeadForm form = new LeadForm();
        form.setName("  Beta Deal  ");
        form.setCompany("  Beta Corp ");
        form.setEmail("  lead@beta.com ");
        form.setPhone(" ");
        form.setSource("  Web  ");
        form.setStatus(LeadStatus.CONTACTED);
        form.setEstimatedValue(new BigDecimal("15000.00"));
        form.setNotes("  Follow up next week  ");

        when(leadRepository.save(any(Lead.class))).thenAnswer(inv -> inv.getArgument(0));

        Lead saved = leadService.create(form);

        assertThat(saved.getName()).isEqualTo("Beta Deal");
        assertThat(saved.getCompany()).isEqualTo("Beta Corp");
        assertThat(saved.getEmail()).isEqualTo("lead@beta.com");
        assertThat(saved.getPhone()).isNull();
        assertThat(saved.getSource()).isEqualTo("Web");
        assertThat(saved.getStatus()).isEqualTo(LeadStatus.CONTACTED);
        assertThat(saved.getEstimatedValue()).isEqualByComparingTo("15000.00");
        assertThat(saved.getNotes()).isEqualTo("Follow up next week");
    }

    @Test
    void updateStatusChangesStageAndSaves() {
        Lead lead = new Lead();
        lead.setStatus(LeadStatus.NEW);
        when(leadRepository.findByIdAndArchivedFalse(7L)).thenReturn(Optional.of(lead));
        when(leadRepository.save(lead)).thenReturn(lead);

        Lead updated = leadService.updateStatus(7L, LeadStatus.WON);

        assertThat(updated.getStatus()).isEqualTo(LeadStatus.WON);
        verify(leadRepository).save(lead);
    }

    @Test
    void archiveSetsArchivedTrue() {
        Lead lead = new Lead();
        when(leadRepository.findByIdAndArchivedFalse(4L)).thenReturn(Optional.of(lead));

        leadService.archive(4L);

        assertThat(lead.isArchived()).isTrue();
        verify(leadRepository).save(lead);
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(leadRepository.findByIdAndArchivedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> leadService.getById(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Lead not found: 99");
    }
}
