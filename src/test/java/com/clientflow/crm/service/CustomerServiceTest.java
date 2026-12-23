package com.clientflow.crm.service;

import com.clientflow.crm.dto.CustomerForm;
import com.clientflow.crm.entity.Customer;
import com.clientflow.crm.repository.CustomerRepository;
import com.clientflow.crm.service.CustomerService.DuplicateCustomerEmailException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void searchCustomersNormalizesKeywordAndFiltersInvalidStatus() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Customer> expected = new PageImpl<>(List.of(new Customer()));
        when(customerRepository.searchCustomers("acme", null, pageable)).thenReturn(expected);

        Page<Customer> actual = customerService.searchCustomers("  acme  ", "INVALID", pageable);

        assertThat(actual).isSameAs(expected);
        verify(customerRepository).searchCustomers("acme", null, pageable);
    }

    @Test
    void findAllUsesNonArchivedRepositoryQuery() {
        Customer c = new Customer();
        c.setName("Acme");
        when(customerRepository.findAllByArchivedFalseOrderByCreatedAtDesc())
                .thenReturn(List.of(c));

        assertThat(customerService.findAll()).containsExactly(c);
        verify(customerRepository).findAllByArchivedFalseOrderByCreatedAtDesc();
        verify(customerRepository, never()).findAll();
    }

    @Test
    void createCustomerTrimsFieldsAndSaves() {
        CustomerForm form = validForm();
        form.setName("  Jane Doe  ");
        form.setCompany("  Acme  ");
        form.setEmail("  jane@acme.com  ");
        form.setPhone("   ");
        form.setStatus("active");

        when(customerRepository.existsByEmailIgnoreCase("jane@acme.com")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer saved = customerService.createCustomer(form);

        assertThat(saved.getName()).isEqualTo("Jane Doe");
        assertThat(saved.getCompany()).isEqualTo("Acme");
        assertThat(saved.getEmail()).isEqualTo("jane@acme.com");
        assertThat(saved.getPhone()).isNull();
        assertThat(saved.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void createCustomerThrowsOnDuplicateEmail() {
        CustomerForm form = validForm();
        when(customerRepository.existsByEmailIgnoreCase("jane@acme.com")).thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer(form))
                .isInstanceOf(DuplicateCustomerEmailException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomerChecksDuplicateEmailExcludingSelf() {
        Customer existing = new Customer();
        existing.setEmail("old@acme.com");
        CustomerForm form = validForm();
        form.setEmail("taken@acme.com");

        when(customerRepository.findByIdAndArchivedFalse(5L)).thenReturn(Optional.of(existing));
        when(customerRepository.existsByEmailIgnoreCaseAndIdNot("taken@acme.com", 5L))
                .thenReturn(true);

        assertThatThrownBy(() -> customerService.updateCustomer(5L, form))
                .isInstanceOf(DuplicateCustomerEmailException.class);
    }

    @Test
    void archiveCustomerSetsArchivedFlag() {
        Customer existing = new Customer();
        existing.setArchived(false);
        when(customerRepository.findByIdAndArchivedFalse(3L)).thenReturn(Optional.of(existing));

        customerService.archiveCustomer(3L);

        assertThat(existing.isArchived()).isTrue();
        verify(customerRepository).save(existing);
    }

    @Test
    void getCustomerThrowsWhenMissingOrArchived() {
        when(customerRepository.findByIdAndArchivedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomer(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Customer not found.");
    }

    private CustomerForm validForm() {
        CustomerForm form = new CustomerForm();
        form.setName("Jane Doe");
        form.setCompany("Acme");
        form.setEmail("jane@acme.com");
        form.setPhone("1234567890");
        form.setStatus("ACTIVE");
        return form;
    }
}
