package com.patika.jobfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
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
import com.patika.jobfinder.domain.enums.PostingStatus;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.DuplicateResourceException;
import com.patika.jobfinder.exception.ErrorCode;
import com.patika.jobfinder.exception.ResourceNotFoundException;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.JobApplicationService;
import com.patika.jobfinder.service.JobPostingService;
import com.patika.jobfinder.service.command.JobPostingCommand;

@SpringBootTest
@ActiveProfiles("test")
class JobApplicationIntegrationTest {

    @Autowired
    private JobApplicationService jobApplicationService;
    @Autowired
    private JobPostingService jobPostingService;
    @Autowired
    private JobPostingRepository jobPostingRepository;
    @Autowired
    private JobSeekerRepository jobSeekerRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private JobApplicationRepository jobApplicationRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
    private JobSeeker ayse;
    private JobSeeker mehmet;
    private JobPosting posting;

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

        ayse = jobSeekerRepository.save(seeker("ayse", "Ayşe", "Yılmaz", JobField.SOFTWARE,
                City.ISTANBUL, 5, MilitaryStatus.DONE));
        mehmet = jobSeekerRepository.save(seeker("mehmet", "Mehmet", "Demir", JobField.DATA,
                City.ANKARA, 3, MilitaryStatus.DEFERRED));

        posting = jobPostingService.create(new JobPostingCommand(null, "Java Backend Developer",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 3,
                EducationLevel.BACHELOR, true, "Java, SQL", "Backend geliştirme",
                new BigDecimal("60000.00"), new BigDecimal("90000.00")), "admin", "127.0.0.1");
    }

    @Test
    void applyCreatesPendingApplicationWithAuditAndCsv() throws IOException {
        JobApplication application = jobApplicationService.apply(
                posting.getId(), ayse.getId(), "Bu pozisyona uygun olduğumu düşünüyorum.", "127.0.0.1");

        assertThat(application.getId()).isNotNull();
        assertThat(application.getReferenceNo()).startsWith("APP-");
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(application.getPosting().getId()).isEqualTo(posting.getId());
        assertThat(application.getApplicant().getId()).isEqualTo(ayse.getId());

        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .contains(AuditEventType.APPLICATION_SUBMITTED);

        String csv = Files.readString(Path.of(dataDir, "job-applications.csv"));
        assertThat(csv).contains(application.getReferenceNo(), "Java Backend Developer", "ayse", "PENDING");

        assertThatThrownBy(() -> jobApplicationService.apply(
                posting.getId(), ayse.getId(), null, "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("zaten başvurdunuz");
    }

    @Test
    void applyToClosedPostingOrAsBlockedSeekerIsRejected() {
        jobPostingService.close(posting.getId(), "admin", "127.0.0.1");
        assertThatThrownBy(() -> jobApplicationService.apply(
                posting.getId(), ayse.getId(), null, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_POSTING_STATE);

        JobPosting second = jobPostingService.create(new JobPostingCommand(null, "Veri Analisti",
                JobField.DATA, City.ANKARA, EmploymentType.FULL_TIME, 2,
                EducationLevel.BACHELOR, false, "Python", "Analiz",
                new BigDecimal("40000.00"), new BigDecimal("60000.00")), "admin", "127.0.0.1");

        JobSeeker blocked = jobSeekerRepository.save(seeker("blocked", "Bloke", "Aday", JobField.DATA,
                City.ANKARA, 2, MilitaryStatus.DONE));
        blocked.setAccountStatus(AccountStatus.BLOCKED);
        jobSeekerRepository.save(blocked);

        assertThatThrownBy(() -> jobApplicationService.apply(
                second.getId(), blocked.getId(), null, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED);
    }

    @Test
    void withdrawWorksOnlyForOwnerAndActiveApplication() {
        JobApplication application = jobApplicationService.apply(
                posting.getId(), ayse.getId(), null, "127.0.0.1");

        assertThatThrownBy(() -> jobApplicationService.withdraw(
                application.getId(), mehmet.getId(), "127.0.0.1"))
                .isInstanceOf(ResourceNotFoundException.class);

        jobApplicationService.withdraw(application.getId(), ayse.getId(), "127.0.0.1");
        assertThat(jobApplicationRepository.findById(application.getId()).orElseThrow().getStatus())
                .isEqualTo(ApplicationStatus.WITHDRAWN);
        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .contains(AuditEventType.APPLICATION_WITHDRAWN);

        assertThatThrownBy(() -> jobApplicationService.withdraw(
                application.getId(), ayse.getId(), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_APPLICATION_STATE);
    }

    @Test
    void adminStatusTransitionsFollowStateRules() {
        JobApplication application = jobApplicationService.apply(
                posting.getId(), ayse.getId(), "Ön yazı", "127.0.0.1");

        JobApplication reviewing = jobApplicationService.updateStatus(
                application.getId(), ApplicationStatus.REVIEWING, "admin", "127.0.0.1");
        assertThat(reviewing.getStatus()).isEqualTo(ApplicationStatus.REVIEWING);
        assertThat(reviewing.getReviewedBy().getUsername()).isEqualTo("admin");
        assertThat(reviewing.getReviewedAt()).isNotNull();

        JobApplication accepted = jobApplicationService.updateStatus(
                application.getId(), ApplicationStatus.ACCEPTED, "admin", "127.0.0.1");
        assertThat(accepted.getStatus()).isEqualTo(ApplicationStatus.ACCEPTED);

        assertThatThrownBy(() -> jobApplicationService.updateStatus(
                application.getId(), ApplicationStatus.REJECTED, "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_APPLICATION_STATE);

        assertThatThrownBy(() -> jobApplicationService.updateStatus(
                application.getId(), ApplicationStatus.WITHDRAWN, "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class);

        assertThatThrownBy(() -> jobApplicationService.withdraw(
                application.getId(), ayse.getId(), "127.0.0.1"))
                .isInstanceOf(BusinessException.class);

        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .contains(AuditEventType.APPLICATION_STATUS_CHANGED);
    }

    @Test
    void applicationQueriesSupportPagingAndFilters() {
        jobApplicationService.apply(posting.getId(), ayse.getId(), null, "127.0.0.1");
        JobApplication mine = jobApplicationService.apply(posting.getId(), mehmet.getId(), null, "127.0.0.1");
        jobApplicationService.updateStatus(mine.getId(), ApplicationStatus.REJECTED, "admin", "127.0.0.1");

        JobPosting second = jobPostingService.create(new JobPostingCommand(null, "Veri Analisti",
                JobField.DATA, City.ANKARA, EmploymentType.FULL_TIME, 2,
                EducationLevel.BACHELOR, false, "Python", "Analiz",
                new BigDecimal("40000.00"), new BigDecimal("60000.00")), "admin", "127.0.0.1");
        jobApplicationService.apply(second.getId(), mehmet.getId(), null, "127.0.0.1");

        assertThat(jobApplicationService.findForSeeker(
                mehmet.getId(), null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(jobApplicationService.findForSeeker(
                mehmet.getId(), ApplicationStatus.REJECTED, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(jobApplicationService.findForAdmin(
                admin.getId(), ApplicationStatus.PENDING, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(jobApplicationService.findForAdmin(
                admin.getId(), null, posting.getId(), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(jobApplicationService.findByPosting(posting.getId())).hasSize(2);

        JobApplicationView view = jobApplicationService.findForSeeker(
                ayse.getId(), null, PageRequest.of(0, 10)).getContent().get(0);
        assertThat(view.matchScore()).isEqualTo(100);
        assertThat(view.applicantName()).isEqualTo("Ayşe Yılmaz");
        assertThat(view.postingTitle()).isEqualTo("Java Backend Developer");
        assertThat(view.status()).isEqualTo(ApplicationStatus.PENDING);
    }

    private JobSeeker seeker(String username, String firstName, String lastName, JobField field,
                             City city, int experience, MilitaryStatus militaryStatus) {
        return JobSeeker.builder()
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
                .build();
    }
}
