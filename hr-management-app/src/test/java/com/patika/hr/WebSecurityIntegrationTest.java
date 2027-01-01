package com.patika.hr;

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
import java.time.LocalDate;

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

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.AuditEventRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.LeaveRequestRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private LeaveRequestRepository leaveRequestRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Employee elif;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        leaveRequestRepository.deleteAll();
        employeeRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "employees.csv"));
        Files.deleteIfExists(Path.of(dataDir, "leaves.csv"));

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test İK")
                .email("admin@test.local")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        elif = employeeRepository.save(Employee.builder()
                .username("elif")
                .fullName("Elif Şahin")
                .email("elif@test.local")
                .passwordHash(passwordEncoder.encode("Employee123!"))
                .department(Department.ENGINEERING)
                .position("Kıdemli Yazılım Geliştirici")
                .employmentType(EmploymentType.FULL_TIME)
                .salary(new BigDecimal("85000.00"))
                .hireDate(LocalDate.now().minusYears(3))
                .accountStatus(AccountStatus.ACTIVE)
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
                .andExpect(content().string(containsString("Çalışan hesabı oluşturun")));
    }

    @Test
    void employeeLoginRedirectsToDashboardAndCannotOpenAdminPages() throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login")
                        .user("elif")
                        .password("Employee123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/employee/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Çalışan Paneli")))
                .andExpect(content().string(containsString("₺85.000,00")));

        mockMvc.perform(get("/employee/leaves").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("İzin Taleplerim")));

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
                .andExpect(content().string(containsString("İK Paneli")));

        mockMvc.perform(get("/api/v1/admin/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeCount").value(1))
                .andExpect(jsonPath("$.totalMonthlyPayroll").value(85000.00));

        mockMvc.perform(get("/admin/employees").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Elif Şahin")));

        mockMvc.perform(get("/admin/leaves").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/payroll").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maaş Raporu")));
    }

    @Test
    void threeBadPasswordsBlockTheAccount() throws Exception {
        mockMvc.perform(formLogin("/login").user("elif").password("wrong-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=1&remaining=2"));

        mockMvc.perform(formLogin("/login").user("elif").password("wrong-2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=1&remaining=1"));

        mockMvc.perform(formLogin("/login").user("elif").password("wrong-3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked=1"));

        mockMvc.perform(formLogin("/login").user("elif").password("Employee123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked=1"));

        Employee blocked = employeeRepository.findById(elif.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(blocked.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
    }

    @Test
    void anonymousApiRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/admin/employees"))
                .andExpect(status().isUnauthorized());
    }
}
