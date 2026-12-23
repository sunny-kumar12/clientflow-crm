package com.clientflow.crm;

import com.clientflow.crm.entity.Customer;
import com.clientflow.crm.entity.Lead;
import com.clientflow.crm.entity.Lead.LeadStatus;
import com.clientflow.crm.repository.CustomerRepository;
import com.clientflow.crm.repository.LeadRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CrmRepositoryIntegrationTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private LeadRepository leadRepository;

    @Test
    void customerSearchAndFindAllExcludeArchivedRecords() {
        Customer active = new Customer();
        active.setName("Alpha Corp");
        active.setCompany("Alpha");
        active.setEmail("alpha@example.com");
        active.setPhone("1112223333");
        active.setStatus("ACTIVE");
        customerRepository.save(active);

        Customer archived = new Customer();
        archived.setName("Alpha Archived");
        archived.setEmail("archived@example.com");
        archived.setStatus("ACTIVE");
        archived.setArchived(true);
        customerRepository.save(archived);

        Page<Customer> page = customerRepository.searchCustomers(
                "alpha", "ACTIVE", PageRequest.of(0, 10)
        );
        assertThat(page.getContent()).extracting(Customer::getName)
                .containsExactly("Alpha Corp");

        List<Customer> allActive = customerRepository.findAllByArchivedFalseOrderByCreatedAtDesc();
        assertThat(allActive).extracting(Customer::getEmail)
                .containsExactly("alpha@example.com");
    }

    @Test
    void leadSummarizeByStatusAggregatesOnlyActiveLeads() {
        saveLead("L1", LeadStatus.NEW, new BigDecimal("1000.00"), false);
        saveLead("L2", LeadStatus.NEW, new BigDecimal("2500.50"), false);
        saveLead("L3", LeadStatus.WON, new BigDecimal("7000.00"), false);
        saveLead("L4", LeadStatus.WON, new BigDecimal("50000.00"), true);

        Map<LeadStatus, LeadRepository.StatusSummary> byStatus = new EnumMap<>(LeadStatus.class);
        for (LeadRepository.StatusSummary row : leadRepository.summarizeByStatus()) {
            byStatus.put(row.getStatus(), row);
        }

        assertThat(byStatus).containsOnlyKeys(LeadStatus.NEW, LeadStatus.WON);
        assertThat(byStatus.get(LeadStatus.NEW).getCount()).isEqualTo(2L);
        assertThat(byStatus.get(LeadStatus.NEW).getTotalValue()).isEqualByComparingTo("3500.50");
        assertThat(byStatus.get(LeadStatus.WON).getCount()).isEqualTo(1L);
        assertThat(byStatus.get(LeadStatus.WON).getTotalValue()).isEqualByComparingTo("7000.00");
    }

    private void saveLead(String name, LeadStatus status, BigDecimal value, boolean archived) {
        Lead lead = new Lead();
        lead.setName(name);
        lead.setStatus(status);
        lead.setEstimatedValue(value);
        lead.setArchived(archived);
        leadRepository.save(lead);
    }
}
