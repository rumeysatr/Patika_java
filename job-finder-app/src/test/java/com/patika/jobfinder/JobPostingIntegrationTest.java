package com.patika.jobfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.AuditEventType;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.domain.enums.PostingStatus;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.ErrorCode;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.FileStorageService;
import com.patika.jobfinder.service.JobPostingService;
import com.patika.jobfinder.service.command.JobPostingCommand;
import com.patika.jobfinder.util.MoneyFormatter;

@SpringBootTest
@ActiveProfiles("test")
class JobPostingIntegrationTest {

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
    @Autowired
    private FileStorageService fileStorageService;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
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

        admin = adminRepository.save(Admin.builder()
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
                .skills("Java, Spring Boot, SQL")
                .workExperience("5 yıl backend")
                .passwordHash(passwordEncoder.encode("Seeker123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }

    @Test
    void createPostingSavesDatabaseAuditAndCsv() throws IOException {
        JobPosting posting = jobPostingService.create(command(null, "Java Backend Developer",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 3,
                EducationLevel.BACHELOR, true, "Java, Spring Boot, SQL",
                "Java ve Spring Boot ile servis geliştirecek aday arıyoruz.",
                "50000.00", "70000.00"), "admin", "127.0.0.1");

        assertThat(posting.getId()).isNotNull();
        assertThat(posting.getStatus()).isEqualTo(PostingStatus.OPEN);
        assertThat(posting.getCompany().getId()).isEqualTo(admin.getId());
        assertThat(posting.getMinExperienceYears()).isEqualTo(3);

        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .containsExactly(AuditEventType.POSTING_CREATED);

        String csv = Files.readString(Path.of(dataDir, "job-postings.csv"));
        assertThat(csv).contains("Java Backend Developer", "Test Teknoloji A.Ş.", "SOFTWARE", "OPEN", "50000.00");
        assertThat(fileStorageService.readJobPostingRecords())
                .anyMatch(line -> line.contains("Java Backend Developer"));
    }

    @Test
    void createPostingValidatesSalaryRangeAndRequiredFields() {
        assertThatThrownBy(() -> jobPostingService.create(command(null, "Hatalı İlan",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 3,
                EducationLevel.BACHELOR, false, "Java", "Açıklama",
                "90000.00", "50000.00"), "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Minimum maaş");

        assertThatThrownBy(() -> jobPostingService.create(command(null, " ",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 3,
                EducationLevel.BACHELOR, false, "Java", "Açıklama",
                "50000.00", "60000.00"), "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("başlığı");

        assertThat(jobPostingRepository.count()).isZero();
    }

    @Test
    void updateCloseAndReopenPostingAreAudited() {
        JobPosting posting = jobPostingService.create(command(null, "Java Developer",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 2,
                EducationLevel.BACHELOR, false, "Java", "İlk açıklama",
                "40000.00", "60000.00"), "admin", "127.0.0.1");

        jobPostingService.update(posting.getId(), command(posting.getId(), "Kıdemli Java Developer",
                JobField.SOFTWARE, City.ANKARA, EmploymentType.CONTRACT, 4,
                EducationLevel.MASTER, true, "Java, Docker", "Güncel açıklama",
                "60000.00", "90000.00"), "admin", "127.0.0.1");

        JobPosting updated = jobPostingRepository.findById(posting.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Kıdemli Java Developer");
        assertThat(updated.getCity()).isEqualTo(City.ANKARA);
        assertThat(updated.getEmploymentType()).isEqualTo(EmploymentType.CONTRACT);
        assertThat(updated.getMinExperienceYears()).isEqualTo(4);
        assertThat(updated.getRequiredEducation()).isEqualTo(EducationLevel.MASTER);
        assertThat(updated.isMilitaryRequired()).isTrue();
        assertThat(updated.getSalaryMax()).isEqualByComparingTo("90000.00");

        jobPostingService.close(posting.getId(), "admin", "127.0.0.1");
        assertThat(jobPostingRepository.findById(posting.getId()).orElseThrow().getStatus())
                .isEqualTo(PostingStatus.CLOSED);
        assertThatThrownBy(() -> jobPostingService.close(posting.getId(), "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_POSTING_STATE);

        jobPostingService.reopen(posting.getId(), "admin", "127.0.0.1");
        assertThat(jobPostingRepository.findById(posting.getId()).orElseThrow().getStatus())
                .isEqualTo(PostingStatus.OPEN);

        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .contains(AuditEventType.POSTING_UPDATED, AuditEventType.POSTING_CLOSED,
                        AuditEventType.POSTING_REOPENED);
    }

    @Test
    void openJobBoardFiltersAndCalculatesMatchScores() {
        JobPosting p1 = jobPostingService.create(command(null, "Java Backend Developer",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 4,
                EducationLevel.BACHELOR, true, "Java, SQL", "Java servis geliştirme",
                "70000.00", "100000.00"), "admin", "127.0.0.1");
        JobPosting p2 = jobPostingService.create(command(null, "Frontend Developer",
                JobField.SOFTWARE, City.ANKARA, EmploymentType.FULL_TIME, 2,
                EducationLevel.BACHELOR, false, "React, CSS", "Arayüz geliştirme",
                "40000.00", "60000.00"), "admin", "127.0.0.1");
        JobPosting p3 = jobPostingService.create(command(null, "Veri Analisti",
                JobField.DATA, City.ISTANBUL, EmploymentType.CONTRACT, 2,
                EducationLevel.BACHELOR, false, "Python, SQL", "Raporlama",
                "45000.00", "65000.00"), "admin", "127.0.0.1");
        JobPosting p4 = jobPostingService.create(command(null, "Kıdemli Yazılım Mimarı",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 10,
                EducationLevel.BACHELOR, false, "Java, Architecture", "Mimari tasarım",
                "90000.00", "130000.00"), "admin", "127.0.0.1");
        JobPosting p5 = jobPostingService.create(command(null, "Kapatılmış İlan",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 1,
                EducationLevel.BACHELOR, false, "Java", "Kapatılmış",
                "30000.00", "40000.00"), "admin", "127.0.0.1");
        jobPostingService.close(p5.getId(), "admin", "127.0.0.1");

        List<JobPostingView> allOpen = jobPostingService.findOpenPostingViews(
                ayse, null, null, null, null, false, PageRequest.of(0, 20)).getContent();
        assertThat(allOpen).hasSize(4);
        assertThat(allOpen).extracting(JobPostingView::title).doesNotContain("Kapatılmış İlan");

        JobPostingView p1View = allOpen.stream().filter(v -> v.id().equals(p1.getId())).findFirst().orElseThrow();
        JobPostingView p2View = allOpen.stream().filter(v -> v.id().equals(p2.getId())).findFirst().orElseThrow();
        JobPostingView p3View = allOpen.stream().filter(v -> v.id().equals(p3.getId())).findFirst().orElseThrow();
        JobPostingView p4View = allOpen.stream().filter(v -> v.id().equals(p4.getId())).findFirst().orElseThrow();

        assertThat(p1View.matchScore()).isEqualTo(100);
        assertThat(p1View.suitable()).isTrue();
        assertThat(p1View.matchedRequirements()).hasSize(5);
        assertThat(p1View.missingRequirements()).isEmpty();

        assertThat(p2View.matchScore()).isEqualTo(85);
        assertThat(p2View.suitable()).isFalse();
        assertThat(p2View.missingRequirements()).contains("Şehir: Ankara");

        assertThat(p3View.matchScore()).isEqualTo(65);
        assertThat(p3View.missingRequirements()).contains("Alan: Veri");

        assertThat(p4View.matchScore()).isEqualTo(75);
        assertThat(p4View.missingRequirements()).contains("En az 10 yıl deneyim");

        List<JobPostingView> suitable = jobPostingService.findOpenPostingViews(
                ayse, null, null, null, null, true, PageRequest.of(0, 20)).getContent();
        assertThat(suitable).hasSize(1);
        assertThat(suitable.get(0).id()).isEqualTo(p1.getId());

        assertThat(jobPostingService.findOpenPostingViews(
                ayse, "Java", JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, false,
                PageRequest.of(0, 20)).getTotalElements()).isEqualTo(2);
        assertThat(jobPostingService.findOpenPostingViews(
                ayse, null, JobField.DATA, null, null, false, PageRequest.of(0, 20)).getTotalElements())
                .isEqualTo(1);
        assertThat(jobPostingService.findOpenPostingViews(
                ayse, null, null, null, EmploymentType.CONTRACT, false, PageRequest.of(0, 20)).getTotalElements())
                .isEqualTo(1);

        List<JobPostingView> recommended = jobPostingService.findRecommendedForSeeker(ayse, 2);
        assertThat(recommended).hasSize(2);
        assertThat(recommended.get(0).id()).isEqualTo(p1.getId());
        assertThat(recommended.get(1).id()).isEqualTo(p2.getId());
        assertThat(MoneyFormatter.formatAmount(p1.getSalaryMin())).contains("70.000,00");
    }

    private JobPostingCommand command(Long postingId, String title, JobField field, City city,
                                      EmploymentType employmentType, int minExperience,
                                      EducationLevel education, boolean militaryRequired,
                                      String skills, String description, String salaryMin, String salaryMax) {
        return new JobPostingCommand(postingId, title, field, city, employmentType, minExperience,
                education, militaryRequired, skills, description,
                new BigDecimal(salaryMin), new BigDecimal(salaryMax));
    }
}
