package com.patika.jobfinder;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.JobApplication;
import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.AuditEventType;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.dto.AdminDashboard;
import com.patika.jobfinder.dto.AuditView;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.dto.JobSeekerDashboard;
import com.patika.jobfinder.dto.LoginEventView;
import com.patika.jobfinder.dto.PageResponse;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.AuditService;
import com.patika.jobfinder.service.DashboardService;
import com.patika.jobfinder.service.FileStorageService;
import com.patika.jobfinder.service.JobApplicationService;
import com.patika.jobfinder.service.JobPostingService;
import com.patika.jobfinder.service.JobSeekerService;
import com.patika.jobfinder.service.command.JobPostingCommand;
import com.patika.jobfinder.service.export.JobApplicationCsvExporter;
import com.patika.jobfinder.service.export.JobPostingCsvExporter;
import com.patika.jobfinder.service.export.JobSeekerCsvExporter;

@SpringBootTest
@ActiveProfiles("test")
class ReportingIntegrationTest {

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private JobSeekerService jobSeekerService;
    @Autowired
    private JobPostingService jobPostingService;
    @Autowired
    private JobApplicationService jobApplicationService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private JobSeekerCsvExporter jobSeekerCsvExporter;
    @Autowired
    private JobPostingCsvExporter jobPostingCsvExporter;
    @Autowired
    private JobApplicationCsvExporter jobApplicationCsvExporter;
    @Autowired
    private JobSeekerRepository jobSeekerRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private JobPostingRepository jobPostingRepository;
    @Autowired
    private JobApplicationRepository jobApplicationRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private FileStorageService fileStorageService;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
    private JobSeeker ayse;
    private JobPosting javaPosting;
    private JobPosting dataPosting;
    private JobPosting frontendPosting;
    private JobPosting productPosting;
    private JobPosting designPosting;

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

        admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test Şirket")
                .email("admin@test.local")
                .companyName("Test Teknoloji A.Ş.")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        ayse = createSeeker("ayse", "Ayşe", "Yılmaz", JobField.SOFTWARE, City.ISTANBUL, 5, MilitaryStatus.DONE);
        JobSeeker mehmet = createSeeker("mehmet", "Mehmet", "Demir", JobField.DATA, City.ANKARA, 3, MilitaryStatus.DEFERRED);
        JobSeeker zeynep = createSeeker("zeynep", "Zeynep", "Kaya", JobField.PRODUCT, City.ISTANBUL, 7, MilitaryStatus.EXEMPT);
        JobSeeker can = createSeeker("can", "Can", "Öztürk", JobField.SOFTWARE, City.IZMIR, 1, MilitaryStatus.DONE);
        createSeeker("deniz", "Deniz", "Arslan", JobField.DESIGN, City.BURSA, 4, MilitaryStatus.NOT_DONE);

        javaPosting = jobPostingService.create(new JobPostingCommand(null, "Kıdemli Java Backend Developer",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 4,
                EducationLevel.BACHELOR, true, "Java, Spring Boot",
                "Backend geliştirme", new BigDecimal("70000.00"), new BigDecimal("100000.00")),
                "admin", "127.0.0.1");
        dataPosting = jobPostingService.create(new JobPostingCommand(null, "Veri Analisti",
                JobField.DATA, City.ANKARA, EmploymentType.FULL_TIME, 2,
                EducationLevel.BACHELOR, false, "Python, SQL",
                "Veri analizi", new BigDecimal("45000.00"), new BigDecimal("65000.00")),
                "admin", "127.0.0.1");
        frontendPosting = jobPostingService.create(new JobPostingCommand(null, "Frontend Developer",
                JobField.SOFTWARE, City.IZMIR, EmploymentType.FULL_TIME, 0,
                EducationLevel.ASSOCIATE, false, "React, CSS",
                "Arayüz geliştirme", new BigDecimal("35000.00"), new BigDecimal("50000.00")),
                "admin", "127.0.0.1");
        productPosting = jobPostingService.create(new JobPostingCommand(null, "Ürün Yöneticisi",
                JobField.PRODUCT, City.ISTANBUL, EmploymentType.FULL_TIME, 5,
                EducationLevel.BACHELOR, false, "Agile, Jira",
                "Ürün yönetimi", new BigDecimal("80000.00"), new BigDecimal("120000.00")),
                "admin", "127.0.0.1");
        designPosting = jobPostingService.create(new JobPostingCommand(null, "UI/UX Tasarımcı",
                JobField.DESIGN, City.BURSA, EmploymentType.CONTRACT, 3,
                EducationLevel.BACHELOR, false, "Figma, UI",
                "Tasarım", new BigDecimal("35000.00"), new BigDecimal("50000.00")),
                "admin", "127.0.0.1");
        jobPostingService.close(designPosting.getId(), "admin", "127.0.0.1");

        jobApplicationService.apply(javaPosting.getId(), ayse.getId(), "Ön yazı", "127.0.0.1");
        JobApplication mehmetApplication = jobApplicationService.apply(
                dataPosting.getId(), mehmet.getId(), null, "127.0.0.1");
        jobApplicationService.updateStatus(mehmetApplication.getId(), ApplicationStatus.REVIEWING, "admin", "127.0.0.1");
        JobApplication zeynepApplication = jobApplicationService.apply(
                productPosting.getId(), zeynep.getId(), null, "127.0.0.1");
        jobApplicationService.updateStatus(zeynepApplication.getId(), ApplicationStatus.ACCEPTED, "admin", "127.0.0.1");
        jobApplicationService.apply(frontendPosting.getId(), can.getId(), null, "127.0.0.1");

        auditService.recordLoginSuccess(ayse, "10.0.0.1");
        auditService.recordLoginSuccess(zeynep, "10.0.0.2");
        auditService.recordAdminLogin(admin, "10.0.0.9");
    }

    @Test
    void adminDashboardAggregatesCandidatesPostingsAndApplications() {
        AdminDashboard dashboard = dashboardService.adminDashboard(admin.getId());

        assertThat(dashboard.candidateCount()).isEqualTo(5);
        assertThat(dashboard.openPostingCount()).isEqualTo(4);
        assertThat(dashboard.totalPostingCount()).isEqualTo(5);
        assertThat(dashboard.applicationCount()).isEqualTo(4);
        assertThat(dashboard.pendingApplicationCount()).isEqualTo(2);
        assertThat(dashboard.todayLoginCount()).isEqualTo(2);
        assertThat(dashboard.fieldDistribution()).hasSize(4);
        assertThat(dashboard.fieldDistribution().get(0).field()).isEqualTo(JobField.SOFTWARE);
        assertThat(dashboard.fieldDistribution().get(0).candidateCount()).isEqualTo(2);
        assertThat(dashboard.fieldDistribution().get(0).sharePercent()).isEqualTo(40);
        assertThat(dashboard.recentPostings()).hasSize(4);
        assertThat(dashboard.recentApplications()).hasSize(4);
        assertThat(dashboard.recentCandidates()).hasSize(4);
    }

    @Test
    void seekerDashboardShowsApplicationsAndRecommendedJobs() {
        JobSeekerDashboard dashboard = dashboardService.seekerDashboard(ayse.getId());

        assertThat(dashboard.fullName()).isEqualTo("Ayşe Yılmaz");
        assertThat(dashboard.applicationCount()).isEqualTo(1);
        assertThat(dashboard.activeApplicationCount()).isEqualTo(1);
        assertThat(dashboard.acceptedApplicationCount()).isZero();
        assertThat(dashboard.recentApplications()).hasSize(1);
        assertThat(dashboard.recentApplications().get(0).postingTitle()).isEqualTo("Kıdemli Java Backend Developer");
        assertThat(dashboard.recommendedJobs()).isNotEmpty();
        assertThat(dashboard.recommendedJobs().get(0).title()).isEqualTo("Kıdemli Java Backend Developer");
        assertThat(dashboard.recommendedJobs().get(0).matchScore()).isEqualTo(100);
    }

    @Test
    void auditTrailAndTodayLoginsAreFiltered() {
        var all = auditService.findAudits(null, PageRequest.of(0, 5));
        assertThat(all.getTotalElements()).isEqualTo(15);
        assertThat(all.getContent()).hasSize(5);

        var submissions = auditService.findAudits(AuditEventType.APPLICATION_SUBMITTED, PageRequest.of(0, 10));
        assertThat(submissions.getTotalElements()).isEqualTo(4);
        assertThat(submissions.getContent().get(0).message()).contains("Başvuru yapıldı");

        var todayLogins = auditService.findTodaySeekerLogins(PageRequest.of(0, 10));
        assertThat(todayLogins.getTotalElements()).isEqualTo(2);
        assertThat(todayLogins.getContent()).extracting(LoginEventView::username)
                .containsExactlyInAnyOrder("ayse", "zeynep");
        assertThat(auditService.countTodaySeekerLogins()).isEqualTo(2);
        assertThat(auditService.findLoginHistory(ayse.getId(), 5)).hasSize(1);
    }

    @Test
    void csvExportersUseHeadersAndNeverIncludePasswords() throws IOException {
        var seekerRecords = jobSeekerService.exportRecords(admin.getId());
        assertThat(seekerRecords).hasSize(5);
        StringWriter seekerWriter = new StringWriter();
        jobSeekerCsvExporter.export(seekerWriter, seekerRecords);
        String seekerCsv = seekerWriter.toString();
        assertThat(seekerCsv)
                .startsWith(JobSeekerCsvExporter.HEADER)
                .contains("Ayşe", "Yılmaz", "SOFTWARE", "BACHELOR", "DONE", "ACTIVE")
                .doesNotContain("Seeker123!", "$2a$");
        assertThat(fileStorageService.readJobSeekerRecords()).isEmpty();

        var postingRecords = jobPostingService.exportRecords(admin.getId());
        assertThat(postingRecords).hasSize(5);
        StringWriter postingWriter = new StringWriter();
        jobPostingCsvExporter.export(postingWriter, postingRecords);
        String postingCsv = postingWriter.toString();
        assertThat(postingCsv)
                .startsWith(JobPostingCsvExporter.HEADER)
                .contains("Kıdemli Java Backend Developer", "Test Teknoloji A.Ş.", "OPEN", "CLOSED");
        assertThat(fileStorageService.readJobPostingRecords()).hasSize(7); // header + 5 creates + 1 close

        var applicationRecords = jobApplicationService.exportRecords(admin.getId());
        assertThat(applicationRecords).hasSize(4);
        StringWriter applicationWriter = new StringWriter();
        jobApplicationCsvExporter.export(applicationWriter, applicationRecords);
        String applicationCsv = applicationWriter.toString();
        assertThat(applicationCsv)
                .startsWith(JobApplicationCsvExporter.HEADER)
                .contains("ayse", "REVIEWING", "ACCEPTED", "PENDING");
        assertThat(fileStorageService.readApplicationRecords()).hasSize(7); // header + 4 apply + 2 status
    }

    @Test
    void candidateDetailAndApplicationPagingExposeConsistentCounts() {
        var detail = jobSeekerService.getProfileDetail(ayse.getId());
        assertThat(detail.fullName()).isEqualTo("Ayşe Yılmaz");
        assertThat(detail.maskedPassword()).isEqualTo("••••••••");
        assertThat(detail.applicationCount()).isEqualTo(1);
        assertThat(detail.activeApplicationCount()).isEqualTo(1);
        assertThat(detail.acceptedApplicationCount()).isZero();

        var candidateApps = jobApplicationService.findForSeeker(
                ayse.getId(), null, PageRequest.of(0, 8));
        assertThat(candidateApps.getTotalElements()).isEqualTo(1);
        JobApplicationView view = candidateApps.getContent().get(0);
        assertThat(view.status()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(view.matchScore()).isEqualTo(100);

        var adminApps = jobApplicationService.findForAdmin(
                admin.getId(), ApplicationStatus.ACCEPTED, null, PageRequest.of(0, 10));
        assertThat(adminApps.getTotalElements()).isEqualTo(1);
        assertThat(adminApps.getContent().get(0).applicantName()).isEqualTo("Zeynep Kaya");

        PageResponse<AuditView> response = PageResponse.from(
                auditService.findAudits(null, PageRequest.of(0, 10)));
        assertThat(response.totalElements()).isEqualTo(15);
        assertThat(response.content()).hasSize(10);
        assertThat(response.totalPages()).isEqualTo(2);
    }

    private JobSeeker createSeeker(String username, String firstName, String lastName, JobField field,
                                   City city, int experience, MilitaryStatus militaryStatus) {
        return jobSeekerRepository.save(JobSeeker.builder()
                .username(username)
                .firstName(firstName)
                .lastName(lastName)
                .email(username + "@test.local")
                .phone("0555 000 00 00")
                .city(city)
                .field(field)
                .experienceYears(experience)
                .educationLevel(EducationLevel.BACHELOR)
                .militaryStatus(militaryStatus)
                .skills("Java, SQL")
                .workExperience("Deneyim")
                .passwordHash(passwordEncoder.encode("Seeker123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }
}
