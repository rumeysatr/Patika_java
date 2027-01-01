package com.patika.onlinecv;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.AuditEventType;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.dto.AdminDashboard;
import com.patika.onlinecv.dto.AuditView;
import com.patika.onlinecv.dto.LoginEventView;
import com.patika.onlinecv.dto.PageResponse;
import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.AuditEventRepository;
import com.patika.onlinecv.repository.CvUserRepository;
import com.patika.onlinecv.service.AuditService;
import com.patika.onlinecv.service.CvScoreService;
import com.patika.onlinecv.service.CvUserService;
import com.patika.onlinecv.service.DashboardService;
import com.patika.onlinecv.service.FileStorageService;
import com.patika.onlinecv.service.export.CvUserCsvExporter;

@SpringBootTest
@ActiveProfiles("test")
class ReportingIntegrationTest {

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private CvUserService cvUserService;
    @Autowired
    private CvScoreService cvScoreService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private CvUserCsvExporter cvUserCsvExporter;
    @Autowired
    private CvUserRepository cvUserRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private FileStorageService fileStorageService;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
    private CvUser ayse;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        cvUserRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "cv-users.csv"));

        admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test İK")
                .email("admin@test.local")
                .companyName("Test Teknoloji A.Ş.")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        ayse = createUser("ayse", "Ayşe", "Yılmaz", JobField.SOFTWARE, City.ISTANBUL, 5,
                LocalDate.now().plusMonths(10));
        createUser("mehmet", "Mehmet", "Demir", JobField.DATA, City.ANKARA, 3,
                LocalDate.now().plusDays(15));
        createUser("zeynep", "Zeynep", "Kaya", JobField.PRODUCT, City.ISTANBUL, 7,
                LocalDate.now().plusMonths(20));
        createUser("can", "Can", "Öztürk", JobField.SOFTWARE, City.IZMIR, 1,
                LocalDate.now().minusDays(10));
        createUser("deniz", "Deniz", "Arslan", JobField.DESIGN, City.BURSA, 4,
                LocalDate.now().plusMonths(6));

        auditService.recordLoginSuccess(ayse, "10.0.0.1");
        auditService.recordLoginSuccess(cvUserRepository.findByUsernameIgnoreCase("zeynep").orElseThrow(),
                "10.0.0.2");
        auditService.recordAdminLogin(admin, "10.0.0.9");
    }

    @Test
    void adminDashboardAggregatesUsersRetentionAndLogins() {
        AdminDashboard dashboard = dashboardService.adminDashboard(admin.getId());

        assertThat(dashboard.userCount()).isEqualTo(5);
        assertThat(dashboard.activeCount()).isEqualTo(5);
        assertThat(dashboard.blockedCount()).isZero();
        assertThat(dashboard.validRetentionCount()).isEqualTo(3);
        assertThat(dashboard.expiringRetentionCount()).isEqualTo(1);
        assertThat(dashboard.expiredRetentionCount()).isEqualTo(1);
        assertThat(dashboard.averageExperience()).isEqualTo(4.0);
        assertThat(dashboard.fieldDistribution()).hasSize(4);
        assertThat(dashboard.fieldDistribution().get(0).field()).isEqualTo(JobField.SOFTWARE);
        assertThat(dashboard.fieldDistribution().get(0).userCount()).isEqualTo(2);
        assertThat(dashboard.fieldDistribution().get(0).sharePercent()).isEqualTo(40);
        assertThat(dashboard.recentUsers()).hasSize(4);
        assertThat(dashboard.todayLoginCount()).isEqualTo(2);
        assertThat(dashboard.recentLogins()).hasSize(2);
    }

    @Test
    void auditTrailAndTodayLoginsAreFiltered() {
        auditService.recordExport("admin", "candidates.csv", 5, "10.0.0.9");

        var all = auditService.findAudits(null, PageRequest.of(0, 5));
        assertThat(all.getTotalElements()).isEqualTo(4);
        assertThat(all.getContent()).hasSize(4);

        var logins = auditService.findAudits(AuditEventType.LOGIN_SUCCESS, PageRequest.of(0, 10));
        assertThat(logins.getTotalElements()).isEqualTo(2);

        var todayLogins = auditService.findTodayUserLogins(PageRequest.of(0, 10));
        assertThat(todayLogins.getTotalElements()).isEqualTo(2);
        assertThat(todayLogins.getContent()).extracting(LoginEventView::username)
                .containsExactlyInAnyOrder("ayse", "zeynep");
        assertThat(auditService.countTodayUserLogins()).isEqualTo(2);
        assertThat(auditService.findLoginHistory(ayse.getId(), 5)).hasSize(1);
        assertThat(auditService.findRecentActivity(ayse.getId(), 5)).hasSize(1);
        assertThat(auditService.countLoginHistory(ayse.getId())).isEqualTo(1);
    }

    @Test
    void csvExporterUsesHeadersAndNeverIncludesPasswords() throws IOException {
        var records = cvUserService.exportRecords(admin.getId());
        assertThat(records).hasSize(5);

        StringWriter writer = new StringWriter();
        cvUserCsvExporter.export(writer, records);
        String csv = writer.toString();

        assertThat(csv)
                .startsWith(CvUserCsvExporter.HEADER)
                .contains("Ayşe", "Yılmaz", "SOFTWARE", "ONE_YEAR", "true", "ACTIVE")
                .doesNotContain("User123!", "$2a$");
        assertThat(fileStorageService.readCvUserRecords()).isEmpty();
    }

    @Test
    void candidateDetailExposeScoresRetentionAndMaskedPassword() {
        var detail = cvUserService.getProfileDetail(ayse.getId());

        assertThat(detail.fullName()).isEqualTo("Ayşe Yılmaz");
        assertThat(detail.maskedPassword()).isEqualTo("••••••••");
        assertThat(detail.strengthScore()).isEqualTo(100);
        assertThat(detail.completenessScore()).isEqualTo(100);
        assertThat(detail.missingCvItems()).isEmpty();
        assertThat(detail.retentionStatus().name()).isEqualTo("ACTIVE");
        assertThat(detail.retentionDaysLeft()).isPositive();

        PageResponse<AuditView> response = PageResponse.from(
                auditService.findAudits(null, PageRequest.of(0, 2)));
        assertThat(response.totalElements()).isEqualTo(3);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(cvScoreService.evaluate(ayse).strength()).isEqualTo(100);
    }

    private CvUser createUser(String username, String firstName, String lastName, JobField field,
                              City city, int experience, LocalDate retentionUntil) {
        return cvUserRepository.save(CvUser.builder()
                .username(username)
                .firstName(firstName)
                .lastName(lastName)
                .email(username + "@test.local")
                .phone("0555 000 00 00")
                .city(city)
                .field(field)
                .headline("Başlık")
                .experienceYears(experience)
                .educationLevel(EducationLevel.BACHELOR)
                .schoolName("Okul")
                .departmentName("Bölüm")
                .graduationYear(2021)
                .militaryStatus(MilitaryStatus.DONE)
                .skills("Java, SQL")
                .languages("İngilizce")
                .certificates("Sertifika")
                .workExperience("Deneyim")
                .summary("Özet")
                .passwordHash(passwordEncoder.encode("User123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .kvkkConsent(true)
                .consentAt(java.time.LocalDateTime.now())
                .retentionPeriod(CvRetentionPeriod.ONE_YEAR)
                .cvRetentionUntil(retentionUntil)
                .cvUpdatedAt(java.time.LocalDateTime.now())
                .admin(admin)
                .build());
    }
}
