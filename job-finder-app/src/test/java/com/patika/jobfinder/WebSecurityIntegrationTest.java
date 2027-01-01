package com.patika.jobfinder;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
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

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private JobSeekerRepository jobSeekerRepository;
    @Autowired
    private JobPostingRepository jobPostingRepository;
    @Autowired
    private JobApplicationRepository jobApplicationRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private JobSeeker ayse;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        jobApplicationRepository.deleteAll();
        jobPostingRepository.deleteAll();
        jobSeekerRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "job-seekers.csv"));
        Files.deleteIfExists(Path.of(dataDir, "job-postings.csv"));
        Files.deleteIfExists(Path.of(dataDir, "job-applications.csv"));

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test Şirket")
                .email("admin@test.local")
                .companyName("Test Teknoloji A.Ş.")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        ayse = jobSeekerRepository.save(JobSeeker.builder()
                .username("ayse")
                .firstName("Ayşe")
                .lastName("Yılmaz")
                .email("ayse@test.local")
                .phone("0532 111 22 33")
                .city(City.ISTANBUL)
                .field(JobField.SOFTWARE)
                .experienceYears(5)
                .educationLevel(EducationLevel.BACHELOR)
                .militaryStatus(MilitaryStatus.DONE)
                .skills("Java, SQL")
                .workExperience("5 yıl backend")
                .passwordHash(passwordEncoder.encode("Seeker123!"))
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
                .andExpect(content().string(containsString("İş arayan hesabı oluşturun")));
    }

    @Test
    void seekerLoginRedirectsToDashboardAndCannotOpenAdminPages() throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login")
                        .user("ayse")
                        .password("Seeker123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/seeker/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/seeker/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("İş Arayan Paneli")))
                .andExpect(content().string(containsString("Ayşe Yılmaz")));

        mockMvc.perform(get("/seeker/jobs").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("İş İlanları")));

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
                .andExpect(content().string(containsString("Şirket Paneli")));

        mockMvc.perform(get("/api/v1/admin/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidateCount").value(1))
                .andExpect(jsonPath("$.openPostingCount").value(0));

        mockMvc.perform(get("/admin/candidates").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ayşe Yılmaz")));

        mockMvc.perform(get("/admin/postings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("İş İlanları")));

        mockMvc.perform(get("/admin/applications").session(session))
                .andExpect(status().isOk());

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

        mockMvc.perform(formLogin("/login").user("ayse").password("Seeker123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked=1"));

        JobSeeker blocked = jobSeekerRepository.findById(ayse.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(blocked.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
    }

    @Test
    void anonymousApiRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/admin/candidates"))
                .andExpect(status().isUnauthorized());
    }
}
