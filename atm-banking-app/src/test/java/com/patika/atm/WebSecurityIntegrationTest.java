package com.patika.atm;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.patika.atm.domain.Admin;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.AuditEventRepository;
import com.patika.atm.repository.CustomerRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private AccountTransactionRepository transactionRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Customer ayse;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        transactionRepository.deleteAll();
        customerRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "customers.csv"));
        Files.deleteIfExists(Path.of(dataDir, "transactions.csv"));

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test Admin")
                .email("admin@test.local")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        ayse = customerRepository.save(Customer.builder()
                .username("ayse")
                .fullName("Ayşe Yılmaz")
                .email("ayse@test.local")
                .passwordHash(passwordEncoder.encode("Customer123!"))
                .balance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }

    @Test
    void loginAndRegisterPagesArePublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tekrar hoş geldiniz")));

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hesap oluşturun")));
    }

    @Test
    void customerLoginRedirectsToDashboardAndCannotOpenAdminPages() throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login")
                        .user("ayse")
                        .password("Customer123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/customer/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/customer/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hesap Özeti")))
                .andExpect(content().string(containsString("₺1.000,00")));

        mockMvc.perform(get("/admin/dashboard").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/dashboard").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminLoginCanReachAdminDashboardAndApi() throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login")
                        .user("admin")
                        .password("Admin123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/admin/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Yönetim Paneli")));

        mockMvc.perform(get("/api/v1/admin/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerCount").value(1))
                .andExpect(jsonPath("$.totalBalance").value(1000.00));

        mockMvc.perform(get("/admin/customers").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ayşe Yılmaz")));

        mockMvc.perform(get("/admin/audits").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void threeBadPasswordsBlockTheAccount() throws Exception {
        mockMvc.perform(formLogin("/login").user("ayse").password("wrong-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=1&remaining=2"));

        mockMvc.perform(formLogin("/login").user("ayse").password("wrong-2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=1&remaining=1"));

        mockMvc.perform(formLogin("/login").user("ayse").password("wrong-3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked=1"));

        mockMvc.perform(formLogin("/login").user("ayse").password("Customer123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked=1"));

        Customer blocked = customerRepository.findById(ayse.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(blocked.getStatus()).isEqualTo(AccountStatus.BLOCKED);
    }

    @Test
    void anonymousApiRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers"))
                .andExpect(status().isUnauthorized());
    }
}
