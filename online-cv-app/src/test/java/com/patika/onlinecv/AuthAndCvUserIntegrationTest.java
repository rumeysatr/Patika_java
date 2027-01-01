package com.patika.onlinecv;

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

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.AuditEvent;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.AuditEventType;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.dto.CvUserDetail;
import com.patika.onlinecv.dto.CvUserSummary;
import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.exception.DuplicateResourceException;
import com.patika.onlinecv.exception.ErrorCode;
import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.AuditEventRepository;
import com.patika.onlinecv.repository.CvUserRepository;
import com.patika.onlinecv.service.AuthService;
import com.patika.onlinecv.service.CvUserService;
import com.patika.onlinecv.service.FileStorageService;
import com.patika.onlinecv.service.command.ProfileUpdateCommand;
import com.patika.onlinecv.service.command.RegisterCommand;
import com.patika.onlinecv.service.command.RetentionRenewCommand;
import com.patika.onlinecv.service.result.LoginOutcome;

@SpringBootTest
@ActiveProfiles("test")
class AuthAndCvUserIntegrationTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private CvUserService cvUserService;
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
                .title("İK Uzmanı")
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
                .graduationYear(2021)
                .militaryStatus(MilitaryStatus.DONE)
                .skills("Java, Spring Boot, SQL")
                .languages("İngilizce (B2)")
                .certificates("Oracle Java SE 11")
                .workExperience("5 yıl backend geliştirme")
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
    void registrationRequiresKvkkConsentAndWritesDatabaseAndCsv() throws IOException {
        RegisterCommand noConsent = registerCommand("noconsent", "noconsent@test.local", false);
        assertThatThrownBy(() -> authService.register(noConsent, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.KVKK_CONSENT_REQUIRED);

        CvUser created = authService.register(registerCommand("newuser", "newuser@test.local", true),
                "127.0.0.1");
        LocalDate expectedUntil = CvRetentionPeriod.TWO_YEARS.calculateUntil(LocalDate.now());

        assertThat(created.getId()).isNotNull();
        assertThat(created.getPasswordHash()).isNotEqualTo("Secret123!").startsWith("$2");
        assertThat(passwordEncoder.matches("Secret123!", created.getPasswordHash())).isTrue();
        assertThat(created.isKvkkConsent()).isTrue();
        assertThat(created.getConsentAt()).isNotNull();
        assertThat(created.getRetentionPeriod()).isEqualTo(CvRetentionPeriod.TWO_YEARS);
        assertThat(created.getCvRetentionUntil()).isEqualTo(expectedUntil);
        assertThat(created.getAdmin().getId()).isEqualTo(admin.getId());

        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .containsExactly(AuditEventType.REGISTER);

        String csv = Files.readString(Path.of(dataDir, "cv-users.csv"));
        assertThat(csv).contains("newuser", "Test", "Kullanici", "DATA", "TWO_YEARS",
                expectedUntil.toString(), "true", "ACTIVE");
        assertThat(csv).doesNotContain("Secret123!", "$2a$");
        assertThat(fileStorageService.readCvUserRecords()).anyMatch(line -> line.contains("newuser"));

        assertThatThrownBy(() -> authService.register(registerCommand("newuser", "copy@test.local", true),
                "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("kullanıcı adı");
        assertThatThrownBy(() -> authService.register(registerCommand("other", "ayse@test.local", true),
                "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("e-posta");
    }

    @Test
    void threeFailedLoginsBlockUserAndAdminUnlocks() {
        LoginOutcome first = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(first.remainingAttempts()).isEqualTo(2);
        LoginOutcome second = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(second.remainingAttempts()).isEqualTo(1);
        LoginOutcome third = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(third.blocked()).isTrue();
        assertThat(third.remainingAttempts()).isZero();

        CvUser blocked = cvUserRepository.findById(ayse.getId()).orElseThrow();
        assertThat(blocked.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
        assertThat(blocked.getFailedLoginAttempts()).isEqualTo(3);
        assertThat(authService.recordFailedLogin("ayse", "10.0.0.1").blocked()).isTrue();

        cvUserService.unlockUser(ayse.getId(), "admin", "10.0.0.1");
        CvUser unlocked = cvUserRepository.findById(ayse.getId()).orElseThrow();
        assertThat(unlocked.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(unlocked.getFailedLoginAttempts()).isZero();

        List<AuditEventType> types = auditEventRepository.findAll().stream().map(AuditEvent::getType).toList();
        assertThat(types).contains(AuditEventType.LOGIN_FAILED, AuditEventType.LOGIN_BLOCKED,
                AuditEventType.USER_UNLOCKED);
    }

    @Test
    void successfulLoginResetsAttemptsAndStoresLastLogin() {
        authService.recordFailedLogin("ayse", "10.0.0.1");
        authService.recordSuccessfulLogin("ayse", "10.0.0.2");

        CvUser user = cvUserRepository.findById(ayse.getId()).orElseThrow();
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLastLoginAt()).isNotNull();
        assertThat(user.getLastLoginIp()).isEqualTo("10.0.0.2");
    }

    @Test
    void profileUpdateChangesFieldsRetentionAndWritesAudit() {
        cvUserService.updateProfile(new ProfileUpdateCommand(
                ayse.getId(), "Ayşe", "Yılmaz", "ayse@test.local", "0532 999 88 77",
                City.ANKARA, JobField.DATA, "Veri Bilimci", 6, EducationLevel.MASTER,
                "ODTÜ", "Veri Bilimi", 2020, MilitaryStatus.EXEMPT,
                "Python, SQL, ML", "İngilizce (C1)", "TensorFlow Certificate",
                "6 yıl veri bilimi", "Veri odaklı", CvRetentionPeriod.TWO_YEARS), "127.0.0.1");

        CvUser updated = cvUserRepository.findById(ayse.getId()).orElseThrow();
        assertThat(updated.getCity()).isEqualTo(City.ANKARA);
        assertThat(updated.getField()).isEqualTo(JobField.DATA);
        assertThat(updated.getHeadline()).isEqualTo("Veri Bilimci");
        assertThat(updated.getExperienceYears()).isEqualTo(6);
        assertThat(updated.getEducationLevel()).isEqualTo(EducationLevel.MASTER);
        assertThat(updated.getMilitaryStatus()).isEqualTo(MilitaryStatus.EXEMPT);
        assertThat(updated.getRetentionPeriod()).isEqualTo(CvRetentionPeriod.TWO_YEARS);
        assertThat(updated.getCvRetentionUntil())
                .isEqualTo(CvRetentionPeriod.TWO_YEARS.calculateUntil(LocalDate.now()));

        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .contains(AuditEventType.CV_UPDATED);
        AuditEvent audit = auditEventRepository.findAll().get(0);
        assertThat(audit.getMessage()).contains("Şehir: İstanbul → Ankara", "Deneyim: 5 yıl → 6 yıl",
                "KVKK saklama süresi");

        CvUserDetail detail = cvUserService.getProfileDetail(ayse.getId());
        assertThat(detail.maskedPassword()).isEqualTo("••••••••");
        assertThat(detail.retentionPeriod()).isEqualTo(CvRetentionPeriod.TWO_YEARS);
        assertThat(detail.companyName()).isEqualTo("Test Teknoloji A.Ş.");
    }

    @Test
    void profileUpdateRejectsDuplicateEmailAndInvalidGraduationYear() {
        CvUser other = cvUserRepository.save(CvUser.builder()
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
                .passwordHash(passwordEncoder.encode("User123!"))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .kvkkConsent(true)
                .retentionPeriod(CvRetentionPeriod.ONE_YEAR)
                .cvRetentionUntil(LocalDate.now().plusMonths(6))
                .admin(admin)
                .build());

        assertThatThrownBy(() -> cvUserService.updateProfile(new ProfileUpdateCommand(
                ayse.getId(), "Ayşe", "Yılmaz", other.getEmail(), "0532 111 22 33",
                City.ISTANBUL, JobField.SOFTWARE, "Başlık", 5, EducationLevel.BACHELOR,
                "Okul", "Bölüm", 2021, MilitaryStatus.DONE, "Java", "İngilizce", "Sertifika",
                "Deneyim", "Özet", CvRetentionPeriod.ONE_YEAR), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class);

        assertThatThrownBy(() -> cvUserService.updateProfile(new ProfileUpdateCommand(
                ayse.getId(), "Ayşe", "Yılmaz", "ayse@test.local", "0532 111 22 33",
                City.ISTANBUL, JobField.SOFTWARE, "Başlık", 5, EducationLevel.BACHELOR,
                "Okul", "Bölüm", 1800, MilitaryStatus.DONE, "Java", "İngilizce", "Sertifika",
                "Deneyim", "Özet", CvRetentionPeriod.ONE_YEAR), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Mezuniyet yılı");
    }

    @Test
    void renewalExtendsExpiredRetentionAndIsAudited() {
        ayse.setCvRetentionUntil(LocalDate.now().minusDays(5));
        ayse.setRetentionPeriod(CvRetentionPeriod.SIX_MONTHS);
        cvUserRepository.save(ayse);

        cvUserService.renewRetention(new RetentionRenewCommand(ayse.getId(), CvRetentionPeriod.ONE_YEAR),
                "127.0.0.1");

        CvUser renewed = cvUserRepository.findById(ayse.getId()).orElseThrow();
        assertThat(renewed.getCvRetentionUntil())
                .isEqualTo(CvRetentionPeriod.ONE_YEAR.calculateUntil(LocalDate.now()));
        assertThat(renewed.getRetentionPeriod()).isEqualTo(CvRetentionPeriod.ONE_YEAR);
        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .contains(AuditEventType.RETENTION_RENEWED);
    }

    @Test
    void candidatePoolIsPagedAndFilteredByMilitaryExperienceAndRetention() {
        for (int i = 1; i <= 11; i++) {
            String number = String.format("%02d", i);
            LocalDate retentionUntil;
            if (i == 7) {
                retentionUntil = LocalDate.now().minusDays(5);
            } else if (i == 8) {
                retentionUntil = LocalDate.now().plusDays(10);
            } else {
                retentionUntil = LocalDate.now().plusMonths(8);
            }
            cvUserRepository.save(CvUser.builder()
                    .username("user" + number)
                    .firstName("Aday")
                    .lastName(number)
                    .email("user" + number + "@test.local")
                    .phone("0555 000 00 " + number)
                    .city(i % 3 == 0 ? City.ANKARA : City.ISTANBUL)
                    .field(i % 2 == 0 ? JobField.DATA : JobField.SOFTWARE)
                    .headline("Başlık " + i)
                    .experienceYears(i)
                    .educationLevel(i % 4 == 0 ? EducationLevel.MASTER : EducationLevel.BACHELOR)
                    .schoolName("Okul " + i)
                    .militaryStatus(i % 3 == 0 ? MilitaryStatus.DONE
                            : (i % 3 == 1 ? MilitaryStatus.NOT_DONE : MilitaryStatus.DEFERRED))
                    .skills("Java, SQL")
                    .workExperience("Deneyim " + i)
                    .passwordHash(passwordEncoder.encode("User123!"))
                    .accountStatus(i == 7 ? AccountStatus.BLOCKED : AccountStatus.ACTIVE)
                    .failedLoginAttempts(i == 7 ? 3 : 0)
                    .kvkkConsent(true)
                    .consentAt(java.time.LocalDateTime.now())
                    .retentionPeriod(CvRetentionPeriod.SIX_MONTHS)
                    .cvRetentionUntil(retentionUntil)
                    .admin(admin)
                    .build());
        }

        Page<CvUserSummary> firstPage = cvUserService.findCandidateViews(
                admin.getId(), null, null, null, null, null, null, null, null,
                PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "id")));
        assertThat(firstPage.getTotalElements()).isEqualTo(12);
        assertThat(firstPage.getContent()).hasSize(5);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);

        Page<CvUserSummary> militaryAndExperience = cvUserService.findCandidateViews(
                admin.getId(), null, null, null, null, MilitaryStatus.DONE, 5, null, null,
                PageRequest.of(0, 10));
        assertThat(militaryAndExperience.getTotalElements()).isEqualTo(3);
        assertThat(militaryAndExperience.getContent())
                .extracting(CvUserSummary::username)
                .containsExactlyInAnyOrder("ayse", "user06", "user09");

        assertThat(cvUserService.findCandidateViews(admin.getId(), null, null, null, null, null, null,
                RetentionStatus.EXPIRED, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
        assertThat(cvUserService.findCandidateViews(admin.getId(), null, null, null, null, null, null,
                RetentionStatus.EXPIRING_SOON, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
        assertThat(cvUserService.findCandidateViews(admin.getId(), null, null, null, null, null, null,
                RetentionStatus.ACTIVE, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(10);
        assertThat(cvUserService.findCandidateViews(admin.getId(), "user07", null, null, null, null, null,
                null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
        assertThat(cvUserService.findCandidateViews(admin.getId(), null, JobField.SOFTWARE, null, null, null,
                null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(7);
        assertThat(cvUserService.findCandidateViews(admin.getId(), null, null, City.ANKARA, null, null,
                null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(3);
        assertThat(cvUserService.findCandidateViews(admin.getId(), null, null, null, EducationLevel.MASTER,
                null, null, null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(2);
        assertThat(cvUserService.findCandidateViews(admin.getId(), null, null, null, null, null, null,
                null, AccountStatus.BLOCKED, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
    }

    private RegisterCommand registerCommand(String username, String email, boolean consent) {
        return new RegisterCommand(
                "Test", "Kullanici", username, email, "0555 000 11 22",
                City.ANKARA, JobField.DATA, "Veri Analisti", 4, EducationLevel.BACHELOR,
                "ODTÜ", "İstatistik", 2022, MilitaryStatus.DONE,
                "Python, SQL", "İngilizce (B1)", "Google Data Analytics",
                "4 yıl veri analizi", "Veri odaklı", CvRetentionPeriod.TWO_YEARS,
                consent, "Secret123!");
    }
}
