package com.patika.onlinecv;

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

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.AuditEventRepository;
import com.patika.onlinecv.repository.CvUserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private CvUserRepository cvUserRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private CvUser ayse;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        cvUserRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "cv-users.csv"));

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test İK")
                .email("admin@test.local")
                .companyName("Test Teknoloji A.Ş.")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        ayse = cvUserRepository.save(CvUser.builder()
                .username("ayse")
                .firstName("Ayşe")
                .lastName("Yılmaz")
                .email("ayse@test.local")
                .phone("0532 111 22 33")
                .city(City.ISTANBUL)
                .field(JobField.SOFTWARE)
                .headline("Kıdemli Java Backend Developer")
                .experienceYears(5)
                .educationLevel(EducationLevel.BACHELOR)
                .schoolName("Kocaeli Üniversitesi")
                .departmentName("Bilgisayar Mühendisliği")
                .militaryStatus(MilitaryStatus.DONE)
                .skills("Java, SQL")
                .languages("İngilizce (B2)")
                .certificates("Oracle Java SE 11")
                .workExperience("5 yıl backend")
                .summary("Backend odaklı")
                .passwordHash(passwordEncoder.encode("User123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .kvkkConsent(true)
                .consentAt(java.time.LocalDateTime.now())
                .retentionPeriod(CvRetentionPeriod.ONE_YEAR)
                .cvRetentionUntil(LocalDate.now().plusMonths(10))
                .cvUpdatedAt(java.time.LocalDateTime.now())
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
                .andExpect(content().string(containsString("CV hesabı oluşturun")));
    }

    @Test
    void userLoginRedirectsToDashboardAndCannotOpenAdminPages() throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login")
                        .user("ayse")
                        .password("User123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/user/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kullanıcı Paneli")))
                .andExpect(content().string(containsString("Ayşe Yılmaz")));

        mockMvc.perform(get("/user/cv").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kıdemli Java Backend Developer")));

        mockMvc.perform(get("/admin/dashboard").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/dashboard").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanDownloadOwnCvAsText() throws Exception {
        MvcResult login = mockMvc.perform(formLogin("/login").user("ayse").password("User123!"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/user/cv/download").session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(containsString("AYŞE YILMAZ")))
                .andExpect(content().string(containsString("İŞ DENEYİMİ")));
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
                .andExpect(jsonPath("$.userCount").value(1))
                .andExpect(jsonPath("$.validRetentionCount").value(1));

        mockMvc.perform(get("/admin/candidates").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ayşe Yılmaz")));

        mockMvc.perform(get("/admin/candidates/" + ayse.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("KVKK &amp; Güvenlik")));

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

        mockMvc.perform(formLogin("/login").user("ayse").password("User123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked=1"));

        CvUser blocked = cvUserRepository.findById(ayse.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(blocked.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
    }

    @Test
    void anonymousApiRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/admin/candidates"))
                .andExpect(status().isUnauthorized());
    }
}
