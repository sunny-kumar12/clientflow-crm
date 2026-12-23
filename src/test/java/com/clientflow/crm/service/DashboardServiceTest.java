package com.clientflow.crm.service;

import com.clientflow.crm.entity.Customer;
import com.clientflow.crm.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void getDashboardDataAggregatesCustomerCountsAndRecentList() {
        Customer recent = new Customer();
        recent.setName("Alice");

        when(customerRepository.countByArchivedFalse()).thenReturn(12L);
        when(customerRepository.countByArchivedFalseAndStatus("ACTIVE")).thenReturn(8L);
        when(customerRepository.countByArchivedFalseAndStatus("INACTIVE")).thenReturn(2L);
        when(customerRepository.countByArchivedFalseAndCreatedAtGreaterThanEqual(any(LocalDateTime.class)))
                .thenReturn(4L);
        when(customerRepository.findTop5ByArchivedFalseOrderByCreatedAtDesc())
                .thenReturn(List.of(recent));

        DashboardService.DashboardData data = dashboardService.getDashboardData();

        assertThat(data.totalCustomers()).isEqualTo(12L);
        assertThat(data.activeCustomers()).isEqualTo(8L);
        assertThat(data.inactiveCustomers()).isEqualTo(2L);
        assertThat(data.newCustomersThisMonth()).isEqualTo(4L);
        assertThat(data.recentCustomers()).containsExactly(recent);
    }
}
