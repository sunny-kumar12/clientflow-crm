package com.clientflow.crm;

import com.clientflow.crm.entity.AppUser;
import com.clientflow.crm.entity.Customer;
import com.clientflow.crm.entity.Interaction;
import com.clientflow.crm.entity.Lead;
import com.clientflow.crm.entity.Lead.LeadStatus;
import com.clientflow.crm.entity.Task;
import com.clientflow.crm.repository.AppUserRepository;
import com.clientflow.crm.repository.CustomerRepository;
import com.clientflow.crm.repository.InteractionRepository;
import com.clientflow.crm.repository.LeadRepository;
import com.clientflow.crm.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CrmModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private InteractionRepository interactionRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ── Auth & Security ──────────────────────────────────────────────

    @Test
    void loginPageIsPublicAndUnauthenticatedRequestsRedirectToLogin() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void formLoginSucceedsWithBootstrappedAdminAndFailsWithWrongPassword() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        mockMvc.perform(formLogin("/login").user("admin").password("wrong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void salesRoleCannotArchiveCustomersOrLeads() throws Exception {
        Customer customer = saveCustomer("Protected Client", "protected@example.com", "ACTIVE", false);
        Lead lead = saveLead("Protected Deal", LeadStatus.NEW, new BigDecimal("1000.00"), false);

        mockMvc.perform(post("/customers/" + customer.getId() + "/archive").with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/leads/" + lead.getId() + "/archive").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void postWithoutCsrfTokenIsForbidden() throws Exception {
        Customer customer = saveCustomer("Csrf Client", "csrf@example.com", "ACTIVE", false);

        mockMvc.perform(post("/customers/" + customer.getId() + "/archive"))
                .andExpect(status().isForbidden());
    }

    // ── Dashboard ────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void rootRedirectsAndDashboardRendersStats() throws Exception {
        saveCustomer("Active Co", "active@example.com", "ACTIVE", false);
        saveCustomer("Inactive Co", "inactive@example.com", "INACTIVE", false);

        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(model().attribute("totalCustomers", 2L))
                .andExpect(model().attribute("activeCustomers", 1L))
                .andExpect(model().attribute("inactiveCustomers", 1L));
    }

    // ── Customers ────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void customerLifecycleCreateSearchEditDuplicateAndArchive() throws Exception {
        mockMvc.perform(get("/customers/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("customers/form"));

        // Validation error
        mockMvc.perform(post("/customers").with(csrf())
                        .param("name", "")
                        .param("email", "not-an-email")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(view().name("customers/form"))
                .andExpect(model().hasErrors());

        // Create
        mockMvc.perform(post("/customers").with(csrf())
                        .param("name", "Acme Client")
                        .param("company", "Acme Inc")
                        .param("email", "acme@example.com")
                        .param("phone", "9876543210")
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"));

        Customer created = customerRepository.findAllByArchivedFalseOrderByCreatedAtDesc().get(0);

        // Duplicate email rejected
        mockMvc.perform(post("/customers").with(csrf())
                        .param("name", "Duplicate")
                        .param("email", "acme@example.com")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(view().name("customers/form"))
                .andExpect(model().attributeHasFieldErrors("customerForm", "email"));

        // Search
        mockMvc.perform(get("/customers").param("keyword", "Acme").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(view().name("customers/list"))
                .andExpect(content().string(containsString("Acme Client")));

        // Edit & update
        mockMvc.perform(get("/customers/" + created.getId() + "/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("customers/form"));

        mockMvc.perform(post("/customers/" + created.getId()).with(csrf())
                        .param("name", "Acme Updated")
                        .param("company", "Acme Corp")
                        .param("email", "acme@example.com")
                        .param("phone", "9876543210")
                        .param("status", "PENDING"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"));

        assertThat(customerRepository.findById(created.getId()).orElseThrow().getName())
                .isEqualTo("Acme Updated");

        // Archive (ADMIN)
        mockMvc.perform(post("/customers/" + created.getId() + "/archive").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customers"));

        assertThat(customerRepository.findByIdAndArchivedFalse(created.getId())).isEmpty();
    }

    // ── Leads ────────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void leadLifecycleAndFormHasNoMarkdownFenceArtifacts() throws Exception {
        mockMvc.perform(get("/leads/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("leads/form"))
                .andExpect(content().string(not(containsString("```"))));

        mockMvc.perform(post("/leads").with(csrf())
                        .param("name", "Enterprise Deal")
                        .param("company", "Globex")
                        .param("email", "deal@globex.com")
                        .param("source", "Referral")
                        .param("status", "NEW")
                        .param("estimatedValue", "25000.00")
                        .param("notes", "VIP prospect"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leads"));

        Lead lead = leadRepository.findAllByArchivedFalseOrderByCreatedAtDesc().get(0);

        mockMvc.perform(get("/leads").param("keyword", "Enterprise").param("status", "NEW"))
                .andExpect(status().isOk())
                .andExpect(view().name("leads/list"))
                .andExpect(content().string(containsString("Enterprise Deal")));

        // Edit form preserves source and notes on model
        mockMvc.perform(get("/leads/" + lead.getId() + "/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("leads/form"))
                .andExpect(content().string(not(containsString("```"))))
                .andExpect(model().attribute("leadForm",
                        org.hamcrest.Matchers.hasProperty("source", org.hamcrest.Matchers.is("Referral"))))
                .andExpect(model().attribute("leadForm",
                        org.hamcrest.Matchers.hasProperty("notes", org.hamcrest.Matchers.is("VIP prospect"))));

        // Archive
        mockMvc.perform(post("/leads/" + lead.getId() + "/archive").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leads"));

        assertThat(leadRepository.findByIdAndArchivedFalse(lead.getId())).isEmpty();
    }

    // ── Pipeline ─────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void pipelineBoardRendersAndUpdatesStageThroughService() throws Exception {
        Lead lead = saveLead("Pipeline Deal", LeadStatus.NEW, new BigDecimal("12000.00"), false);

        mockMvc.perform(get("/pipeline"))
                .andExpect(status().isOk())
                .andExpect(view().name("pipeline/board"))
                .andExpect(content().string(containsString("Pipeline Deal")));

        mockMvc.perform(post("/pipeline/" + lead.getId() + "/status").with(csrf())
                        .param("status", "PROPOSAL"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pipeline"));

        assertThat(leadRepository.findById(lead.getId()).orElseThrow().getStatus())
                .isEqualTo(LeadStatus.PROPOSAL);
    }

    // ── Interactions ─────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void interactionListCreateAndDelete() throws Exception {
        Customer customer = saveCustomer("Call Client", "call@example.com", "ACTIVE", false);
        Lead lead = saveLead("Call Lead", LeadStatus.CONTACTED, new BigDecimal("5000.00"), false);

        mockMvc.perform(get("/interactions/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("interactions/form"));

        mockMvc.perform(post("/interactions").with(csrf())
                        .param("type", "CALL")
                        .param("interactionDate", LocalDateTime.of(2026, 12, 20, 10, 30).toString())
                        .param("subject", "Discovery Call")
                        .param("notes", "Discussed scope")
                        .param("customerId", customer.getId().toString())
                        .param("leadId", lead.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interactions"));

        Interaction saved = interactionRepository.findAllByOrderByInteractionDateDesc().get(0);
        assertThat(saved.getCustomer().getId()).isEqualTo(customer.getId());
        assertThat(saved.getLead().getId()).isEqualTo(lead.getId());

        mockMvc.perform(get("/interactions"))
                .andExpect(status().isOk())
                .andExpect(view().name("interactions/list"))
                .andExpect(content().string(containsString("Discovery Call")));

        mockMvc.perform(post("/interactions/" + saved.getId() + "/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interactions"));

        assertThat(interactionRepository.findById(saved.getId())).isEmpty();
    }

    // ── Tasks ────────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void taskListCreateEditAndDelete() throws Exception {
        Customer customer = saveCustomer("Task Client", "task@example.com", "ACTIVE", false);

        mockMvc.perform(get("/tasks/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/form"));

        mockMvc.perform(post("/tasks").with(csrf())
                        .param("title", "Send Proposal")
                        .param("description", "Email PDF quote")
                        .param("status", "TODO")
                        .param("priority", "HIGH")
                        .param("dueDate", LocalDate.of(2026, 12, 30).toString())
                        .param("customerId", customer.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"));

        Task saved = taskRepository.findAllByOrderByDueDateAsc().get(0);

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/list"))
                .andExpect(content().string(containsString("Send Proposal")));

        mockMvc.perform(get("/tasks/" + saved.getId() + "/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/form"));

        mockMvc.perform(post("/tasks/" + saved.getId() + "/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tasks"));

        assertThat(taskRepository.findById(saved.getId())).isEmpty();
    }

    // ── Reports ──────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void reportsPageRendersDbAggregatedMetricsExcludingArchivedLeads() throws Exception {
        saveLead("Open Deal", LeadStatus.QUALIFIED, new BigDecimal("4000.00"), false);
        saveLead("Won Deal", LeadStatus.WON, new BigDecimal("6000.00"), false);
        saveLead("Lost Deal", LeadStatus.LOST, new BigDecimal("2000.00"), false);
        saveLead("Archived Won", LeadStatus.WON, new BigDecimal("99999.00"), true);

        var result = mockMvc.perform(get("/reports"))
                .andExpect(status().isOk())
                .andExpect(view().name("reports"))
                .andExpect(content().string(containsString("6000.00")))
                .andExpect(content().string(containsString("[\"NEW\",\"CONTACTED\",\"QUALIFIED\",\"PROPOSAL\",\"WON\",\"LOST\"]")))
                .andExpect(content().string(containsString("[0,0,1,0,1,1]")))
                .andReturn();

        var report = (com.clientflow.crm.service.ReportsService.ReportData)
                result.getModelAndView().getModel().get("report");
        assertThat(report.totalLeads()).isEqualTo(3L);
        assertThat(report.wonDeals()).isEqualTo(1L);
        assertThat(report.lostDeals()).isEqualTo(1L);
        assertThat(report.openPipelineValue()).isEqualByComparingTo("4000.00");
        assertThat(report.wonValue()).isEqualByComparingTo("6000.00");
        assertThat(report.winRate()).isCloseTo(50.0, org.assertj.core.api.Assertions.within(0.001));
    }

    // ── Settings ─────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "sales", roles = "SALES")
    void settingsPageRendersAndChangesPassword() throws Exception {
        mockMvc.perform(get("/settings"))
                .andExpect(status().isOk())
                .andExpect(view().name("settings/index"))
                .andExpect(content().string(containsString("sales")));

        // Mismatch returns errorMessage
        mockMvc.perform(post("/settings/password").with(csrf())
                        .param("currentPassword", "sales123")
                        .param("newPassword", "brandNew123")
                        .param("confirmPassword", "mismatch123"))
                .andExpect(status().isOk())
                .andExpect(view().name("settings/index"))
                .andExpect(model().attributeExists("errorMessage"));

        // Valid change updates DB hash
        mockMvc.perform(post("/settings/password").with(csrf())
                        .param("currentPassword", "sales123")
                        .param("newPassword", "brandNew123")
                        .param("confirmPassword", "brandNew123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/settings"));

        AppUser updated = appUserRepository.findByUsernameIgnoreCase("sales").orElseThrow();
        assertThat(passwordEncoder.matches("brandNew123", updated.getPasswordHash())).isTrue();
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private Customer saveCustomer(String name, String email, String status, boolean archived) {
        Customer c = new Customer();
        c.setName(name);
        c.setCompany(name + " Ltd");
        c.setEmail(email);
        c.setStatus(status);
        c.setArchived(archived);
        return customerRepository.save(c);
    }

    private Lead saveLead(String name, LeadStatus status, BigDecimal value, boolean archived) {
        Lead l = new Lead();
        l.setName(name);
        l.setCompany(name + " Co");
        l.setStatus(status);
        l.setEstimatedValue(value);
        l.setArchived(archived);
        return leadRepository.save(l);
    }
}
