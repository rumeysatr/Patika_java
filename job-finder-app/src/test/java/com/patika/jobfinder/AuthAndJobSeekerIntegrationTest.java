package com.patika.jobfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.AuditEvent;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.AuditEventType;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.dto.JobSeekerDetail;
import com.patika.jobfinder.dto.JobSeekerSummary;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.DuplicateResourceException;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.AuthService;
import com.patika.jobfinder.service.FileStorageService;
import com.patika.jobfinder.service.JobSeekerService;
import com.patika.jobfinder.service.command.ProfileUpdateCommand;
import com.patika.jobfinder.service.command.RegisterCommand;
import com.patika.jobfinder.service.result.LoginOutcome;

@SpringBootTest
@ActiveProfiles("test")
class AuthAndJobSeekerIntegrationTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private JobSeekerService jobSeekerService;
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
                .title("İşe Alım Yöneticisi")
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
                .workExperience("5 yıl backend geliştirme")
                .about("Backend odaklı")
                .passwordHash(passwordEncoder.encode("Seeker123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }

    @Test
    void registrationHashesPasswordAndWritesDatabaseAndCsv() throws IOException {
        JobSeeker created = authService.register(new RegisterCommand(
                "Test", "Aday", "newuser", "newuser@test.local", "0555 000 11 22",
                City.ANKARA, JobField.DATA, 3, EducationLevel.BACHELOR, MilitaryStatus.DONE,
                "Python, SQL", "3 yıl veri analizi", "Kısa özet", "Secret123!"), "127.0.0.1");

        assertThat(created.getId()).isNotNull();
        assertThat(created.getPasswordHash()).isNotEqualTo("Secret123!").startsWith("$2");
        assertThat(passwordEncoder.matches("Secret123!", created.getPasswordHash())).isTrue();
        assertThat(created.getAdmin().getId()).isEqualTo(admin.getId());
        assertThat(created.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(created.getExperienceYears()).isEqualTo(3);

        String csv = Files.readString(Path.of(dataDir, "job-seekers.csv"));
        assertThat(csv).contains("newuser", "Test", "Aday", "newuser@test.local", "DATA", "BACHELOR", "DONE", "ACTIVE");
        assertThat(csv).doesNotContain("Secret123!", "$2a$");
        assertThat(fileStorageService.readJobSeekerRecords())
                .anyMatch(line -> line.contains("newuser"));

        assertThatThrownBy(() -> authService.register(new RegisterCommand(
                "Kopya", "Kişi", "newuser", "copy@test.local", "0555 111 22 33",
                City.ANKARA, JobField.DATA, 1, EducationLevel.BACHELOR, MilitaryStatus.DONE,
                "SQL", "Deneyim", null, "Secret123!"), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("kullanıcı adı");

        assertThatThrownBy(() -> authService.register(new RegisterCommand(
                "Kopya", "Kişi", "otheruser", "ayse@test.local", "0555 111 22 33",
                City.ANKARA, JobField.DATA, 1, EducationLevel.BACHELOR, MilitaryStatus.DONE,
                "SQL", "Deneyim", null, "Secret123!"), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("e-posta");
    }

    @Test
    void threeFailedLoginsBlockSeekerAndAdminUnlocks() {
        LoginOutcome first = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(first.remainingAttempts()).isEqualTo(2);
        assertThat(first.blocked()).isFalse();

        LoginOutcome second = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(second.remainingAttempts()).isEqualTo(1);

        LoginOutcome third = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(third.blocked()).isTrue();
        assertThat(third.remainingAttempts()).isZero();

        JobSeeker blocked = jobSeekerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(blocked.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
        assertThat(blocked.getFailedLoginAttempts()).isEqualTo(3);
        assertThat(authService.recordFailedLogin("ayse", "10.0.0.1").blocked()).isTrue();

        jobSeekerService.unlockSeeker(ayse.getId(), "admin", "10.0.0.1");
        JobSeeker unlocked = jobSeekerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(unlocked.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(unlocked.getFailedLoginAttempts()).isZero();

        List<AuditEventType> types = auditEventRepository.findAll().stream().map(AuditEvent::getType).toList();
        assertThat(types).contains(AuditEventType.LOGIN_FAILED, AuditEventType.LOGIN_BLOCKED,
                AuditEventType.JOB_SEEKER_UNLOCKED);
    }

    @Test
    void successfulLoginResetsAttemptsAndStoresLastLogin() {
        authService.recordFailedLogin("ayse", "10.0.0.1");
        authService.recordSuccessfulLogin("ayse", "10.0.0.2");

        JobSeeker seeker = jobSeekerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(seeker.getFailedLoginAttempts()).isZero();
        assertThat(seeker.getLastLoginAt()).isNotNull();
        assertThat(seeker.getLastLoginIp()).isEqualTo("10.0.0.2");
    }

    @Test
    void profileUpdateChangesFieldsAndWritesAudit() {
        jobSeekerService.updateProfile(new ProfileUpdateCommand(
                ayse.getId(), "Ayşe", "Yılmaz", "ayse@test.local", "0532 999 88 77",
                City.ANKARA, JobField.DATA, 6, EducationLevel.MASTER, MilitaryStatus.EXEMPT,
                "Python, SQL, Machine Learning", "6 yıl veri bilimi", "Veri odaklı"), "127.0.0.1");

        JobSeeker updated = jobSeekerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(updated.getCity()).isEqualTo(City.ANKARA);
        assertThat(updated.getField()).isEqualTo(JobField.DATA);
        assertThat(updated.getExperienceYears()).isEqualTo(6);
        assertThat(updated.getEducationLevel()).isEqualTo(EducationLevel.MASTER);
        assertThat(updated.getMilitaryStatus()).isEqualTo(MilitaryStatus.EXEMPT);
        assertThat(updated.getPhone()).isEqualTo("0532 999 88 77");

        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .contains(AuditEventType.PROFILE_UPDATED);
        AuditEvent audit = auditEventRepository.findAll().get(0);
        assertThat(audit.getMessage()).contains("Şehir: İstanbul → Ankara", "Deneyim: 5 yıl → 6 yıl");

        JobSeekerDetail detail = jobSeekerService.getProfileDetail(ayse.getId());
        assertThat(detail.maskedPassword()).isEqualTo("••••••••");
        assertThat(detail.experienceYears()).isEqualTo(6);
        assertThat(detail.companyName()).isEqualTo("Test Teknoloji A.Ş.");
    }

    @Test
    void profileUpdateRejectsDuplicateEmailAndInvalidExperience() {
        JobSeeker other = jobSeekerRepository.save(JobSeeker.builder()
                .username("mehmet")
                .firstName("Mehmet")
                .lastName("Demir")
                .email("mehmet@test.local")
                .phone("0533 222 33 44")
                .city(City.ANKARA)
                .field(JobField.DATA)
                .experienceYears(3)
                .educationLevel(EducationLevel.BACHELOR)
                .militaryStatus(MilitaryStatus.DEFERRED)
                .passwordHash(passwordEncoder.encode("Seeker123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());

        assertThatThrownBy(() -> jobSeekerService.updateProfile(new ProfileUpdateCommand(
                ayse.getId(), "Ayşe", "Yılmaz", other.getEmail(), "0532 111 22 33",
                City.ISTANBUL, JobField.SOFTWARE, 5, EducationLevel.BACHELOR, MilitaryStatus.DONE,
                "Java", "Deneyim", null), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class);

        assertThatThrownBy(() -> jobSeekerService.updateProfile(new ProfileUpdateCommand(
                ayse.getId(), "Ayşe", "Yılmaz", "ayse@test.local", "0532 111 22 33",
                City.ISTANBUL, JobField.SOFTWARE, 61, EducationLevel.BACHELOR, MilitaryStatus.DONE,
                "Java", "Deneyim", null), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Deneyim yılı");
    }

    @Test
    void candidateListIsPagedAndFilteredByMilitaryAndExperience() {
        for (int i = 1; i <= 11; i++) {
            String number = String.format("%02d", i);
            jobSeekerRepository.save(JobSeeker.builder()
                    .username("user" + number)
                    .firstName("Aday")
                    .lastName(number)
                    .email("user" + number + "@test.local")
                    .phone("0555 000 00 " + number)
                    .city(i % 3 == 0 ? City.ANKARA : City.ISTANBUL)
                    .field(i % 2 == 0 ? JobField.DATA : JobField.SOFTWARE)
                    .experienceYears(i)
                    .educationLevel(i % 4 == 0 ? EducationLevel.MASTER : EducationLevel.BACHELOR)
                    .militaryStatus(i % 3 == 0 ? MilitaryStatus.DONE
                            : (i % 3 == 1 ? MilitaryStatus.NOT_DONE : MilitaryStatus.DEFERRED))
                    .skills("Java, SQL")
                    .workExperience("Deneyim " + i)
                    .passwordHash(passwordEncoder.encode("Seeker123!"))
                    .accountStatus(i == 7 ? AccountStatus.BLOCKED : AccountStatus.ACTIVE)
                    .failedLoginAttempts(i == 7 ? 3 : 0)
                    .admin(admin)
                    .build());
        }

        Page<JobSeekerSummary> firstPage = jobSeekerService.findCandidateViews(
                admin.getId(), null, null, null, null, null, null, null,
                PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "id")));
        assertThat(firstPage.getTotalElements()).isEqualTo(12);
        assertThat(firstPage.getContent()).hasSize(5);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);

        Page<JobSeekerSummary> militaryAndExperience = jobSeekerService.findCandidateViews(
                admin.getId(), null, null, null, null, MilitaryStatus.DONE, 5, null,
                PageRequest.of(0, 10));
        assertThat(militaryAndExperience.getTotalElements()).isEqualTo(3);
        assertThat(militaryAndExperience.getContent())
                .extracting(JobSeekerSummary::username)
                .containsExactlyInAnyOrder("ayse", "user06", "user09");

        assertThat(jobSeekerService.findCandidateViews(admin.getId(), null, JobField.SOFTWARE,
                null, null, null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(7);
        assertThat(jobSeekerService.findCandidateViews(admin.getId(), null, null, City.ANKARA,
                null, null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(3);
        assertThat(jobSeekerService.findCandidateViews(admin.getId(), null, null, null,
                EducationLevel.MASTER, null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(2);
        assertThat(jobSeekerService.findCandidateViews(admin.getId(), null, null, null, null,
                null, null, AccountStatus.BLOCKED, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
        assertThat(jobSeekerService.findCandidateViews(admin.getId(), "user07", null, null, null,
                null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
    }
}
