package com.patika.jobfinder.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.AuditEvent;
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
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.FileStorageService;
import com.patika.jobfinder.service.JobApplicationFileRecord;
import com.patika.jobfinder.service.JobPostingFileRecord;
import com.patika.jobfinder.service.JobSeekerFileRecord;

/**
 * Creates demo accounts, job postings, applications and login history on an empty database
 * so the UI is immediately explorable. Disable with {@code app.seed.enabled=false}.
 *
 * <p>Demo credentials (documented in README): admin / Admin123!, seekers / Seeker123!</p>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");
    private static final String DEMO_ADMIN_PASSWORD = "Admin123!";
    private static final String DEMO_SEEKER_PASSWORD = "Seeker123!";

    private final AdminRepository adminRepository;
    private final JobSeekerRepository jobSeekerRepository;
    private final JobPostingRepository jobPostingRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public DataInitializer(AdminRepository adminRepository,
                           JobSeekerRepository jobSeekerRepository,
                           JobPostingRepository jobPostingRepository,
                           JobApplicationRepository jobApplicationRepository,
                           AuditEventRepository auditEventRepository,
                           PasswordEncoder passwordEncoder,
                           FileStorageService fileStorageService) {
        this.adminRepository = adminRepository;
        this.jobSeekerRepository = jobSeekerRepository;
        this.jobPostingRepository = jobPostingRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminRepository.count() > 0 || jobSeekerRepository.count() > 0) {
            log.info("Database already contains data; demo seed skipped.");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tenDaysAgo = now.minusDays(10);

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Patika Teknoloji İşe Alım")
                .email("admin@patikajobs.local")
                .companyName("Patika Teknoloji A.Ş.")
                .title("İşe Alım Yöneticisi")
                .website("https://patikajobs.local")
                .passwordHash(passwordEncoder.encode(DEMO_ADMIN_PASSWORD))
                .enabled(true)
                .createdAt(tenDaysAgo)
                .build());

        JobSeeker ayse = createSeeker(admin, "ayse", "Ayşe", "Yılmaz", "ayse.yilmaz@example.com",
                "0532 111 22 33", City.ISTANBUL, JobField.SOFTWARE, 5, EducationLevel.BACHELOR,
                MilitaryStatus.DONE, "Java, Spring Boot, SQL, React",
                "5 yıl boyunca e-ticaret ve bankacılık projelerinde Java backend geliştirdi; REST API, "
                        + "veritabanı tasarımı ve ekip içi kod incelemeleri yaptı.",
                "Backend geliştirmeye odaklı, temiz kod ve test kültürünü önemseyen bir mühendis.",
                tenDaysAgo);

        JobSeeker mehmet = createSeeker(admin, "mehmet", "Mehmet", "Demir", "mehmet.demir@example.com",
                "0533 222 33 44", City.ANKARA, JobField.DATA, 3, EducationLevel.BACHELOR,
                MilitaryStatus.DEFERRED, "Python, SQL, Pandas, Power BI",
                "3 yıl boyunca perakende verileri üzerinde raporlama ve tahmin modelleri geliştirdi.",
                "Veri analizi ve görselleştirme konularında çalışmayı seviyor.",
                tenDaysAgo.plusHours(1));

        JobSeeker zeynep = createSeeker(admin, "zeynep", "Zeynep", "Kaya", "zeynep.kaya@example.com",
                "0534 333 44 55", City.ISTANBUL, JobField.PRODUCT, 7, EducationLevel.MASTER,
                MilitaryStatus.EXEMPT, "Ürün Yönetimi, Agile, Jira, Roadmap",
                "7 yıl boyunca mobil uygulama ve SaaS ürünlerinde ürün yöneticisi olarak çalıştı.",
                "Kullanıcı odaklı ürün keşfi ve veriye dayalı karar alma konusunda deneyimli.",
                tenDaysAgo.plusHours(2));

        JobSeeker can = createSeeker(admin, "can", "Can", "Öztürk", "can.ozturk@example.com",
                "0535 444 55 66", City.IZMIR, JobField.SOFTWARE, 1, EducationLevel.ASSOCIATE,
                MilitaryStatus.DONE, "JavaScript, HTML, CSS, Git",
                "1 yıl boyunca küçük işletmeler için tanıtım siteleri ve arayüz geliştirdi.",
                "Frontend geliştirmeye başlamak ve React ekosisteminde ilerlemek istiyor.",
                tenDaysAgo.plusHours(3));

        JobSeeker deniz = createSeeker(admin, "deniz", "Deniz", "Arslan", "deniz.arslan@example.com",
                "0536 555 66 77", City.BURSA, JobField.DESIGN, 4, EducationLevel.BACHELOR,
                MilitaryStatus.NOT_DONE, "Figma, UI/UX, Prototipleme",
                "4 yıl boyunca kurumsal web uygulamaları için arayüz ve kullanıcı deneyimi tasarladı.",
                "Tasarım sistemleri ve erişilebilirlik konularına ilgili.",
                tenDaysAgo.plusHours(4));

        seedRegistrationAudit(ayse, tenDaysAgo);
        seedRegistrationAudit(mehmet, tenDaysAgo.plusHours(1));
        seedRegistrationAudit(zeynep, tenDaysAgo.plusHours(2));
        seedRegistrationAudit(can, tenDaysAgo.plusHours(3));
        seedRegistrationAudit(deniz, tenDaysAgo.plusHours(4));

        JobPosting javaDeveloper = createPosting(admin, "Kıdemli Java Backend Developer",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 4, EducationLevel.BACHELOR,
                true, "Java, Spring Boot, SQL, Docker",
                "Ödeme ve sipariş servislerinin geliştirilmesinde görev alacak, katmanlı mimari ve "
                        + "test otomasyonuna önem veren bir backend geliştirici arıyoruz.",
                "70000.00", "100000.00", PostingStatus.OPEN, now.minusDays(5));

        JobPosting dataAnalyst = createPosting(admin, "Veri Analisti",
                JobField.DATA, City.ANKARA, EmploymentType.FULL_TIME, 2, EducationLevel.BACHELOR,
                false, "Python, SQL, Power BI",
                "Satış ve operasyon verilerinden içgörü üretecek, raporlama panoları hazırlayacak "
                        + "bir veri analisti arıyoruz.",
                "45000.00", "65000.00", PostingStatus.OPEN, now.minusDays(4));

        JobPosting frontendDeveloper = createPosting(admin, "Frontend Developer (React)",
                JobField.SOFTWARE, City.ISTANBUL, EmploymentType.FULL_TIME, 2, EducationLevel.ASSOCIATE,
                false, "JavaScript, React, CSS",
                "Müşteri panellerimizin arayüzlerini React ile geliştirecek, tasarım sistemine uyumlu "
                        + "bileşenler üretecek bir geliştirici arıyoruz.",
                "40000.00", "60000.00", PostingStatus.OPEN, now.minusDays(3));

        JobPosting productManager = createPosting(admin, "Ürün Yöneticisi",
                JobField.PRODUCT, City.ISTANBUL, EmploymentType.FULL_TIME, 5, EducationLevel.BACHELOR,
                false, "Agile, Jira, Roadmap",
                "Ürün yol haritasını yönetecek, paydaşlarla çalışacak ve kullanıcı geri bildirimlerini "
                        + "ürün kararlarına dönüştürecek bir ürün yöneticisi arıyoruz.",
                "80000.00", "120000.00", PostingStatus.OPEN, now.minusDays(2));

        JobPosting uiDesigner = createPosting(admin, "UI/UX Tasarımcı",
                JobField.DESIGN, City.BURSA, EmploymentType.CONTRACT, 3, EducationLevel.BACHELOR,
                false, "Figma, UI, UX",
                "Kurumsal uygulamalar için kullanıcı akışları, wireframe ve yüksek çözünürlüklü "
                        + "arayüz tasarımları hazırlayacak bir tasarımcı arıyoruz.",
                "35000.00", "50000.00", PostingStatus.OPEN, now.minusDays(1));

        JobPosting juniorDeveloper = createPosting(admin, "Junior Backend Developer",
                JobField.SOFTWARE, City.IZMIR, EmploymentType.FULL_TIME, 0, EducationLevel.ASSOCIATE,
                true, "Java, Git, SQL",
                "Java ve Spring Boot ile backend geliştirmeye başlayacak, mentorluk eşliğinde "
                        + "servis geliştirecek bir junior geliştirici arıyoruz.",
                "30000.00", "40000.00", PostingStatus.OPEN, now.minusHours(12));

        JobPosting salesRepresentative = createPosting(admin, "Satış Temsilcisi",
                JobField.SALES, City.ISTANBUL, EmploymentType.FULL_TIME, 1, EducationLevel.HIGH_SCHOOL,
                false, "İletişim, CRM",
                "Kurumsal müşterilerle ilişkileri yönetecek ve satış hedeflerini takip edecek bir "
                        + "satış temsilcisi arıyoruz.",
                "28000.00", "35000.00", PostingStatus.CLOSED, now.minusDays(8));
        auditEventRepository.save(AuditEvent.builder()
                .type(AuditEventType.POSTING_CLOSED)
                .actorUsername(admin.getUsername())
                .message("İlan kapatıldı: " + salesRepresentative.getTitle() + ".")
                .ipAddress("127.0.0.1")
                .createdAt(now.minusDays(6))
                .build());

        createApplication(ayse, javaDeveloper, "APP-SEED-0001", ApplicationStatus.PENDING,
                "Java backend alanında 5 yıllık deneyimimle ekibinize katkı sağlamak istiyorum.",
                now.minusDays(2), null, null, admin);
        createApplication(mehmet, dataAnalyst, "APP-SEED-0002", ApplicationStatus.REVIEWING,
                "Python ve SQL ile hazırladığım raporlama projelerini paylaşmak isterim.",
                now.minusHours(30), now.minusHours(6), admin, admin);
        createApplication(zeynep, productManager, "APP-SEED-0003", ApplicationStatus.ACCEPTED,
                "Ürün yönetimi deneyimim ve yol haritası çalışmalarım bu pozisyonla örtüşüyor.",
                now.minusDays(3), now.minusDays(1), admin, admin);
        createApplication(can, juniorDeveloper, "APP-SEED-0004", ApplicationStatus.PENDING,
                "Java ve Spring Boot öğrenmeye devam ediyorum, junior pozisyonuna başvurmak istiyorum.",
                now.minusHours(10), null, null, admin);
        createApplication(deniz, uiDesigner, "APP-SEED-0005", ApplicationStatus.REJECTED,
                "Figma ve tasarım sistemi deneyimimle katkı sağlayabilirim.",
                now.minusDays(2), now.minusDays(1), admin, admin);
        createApplication(ayse, frontendDeveloper, "APP-SEED-0006", ApplicationStatus.REVIEWING,
                "React tarafında da deneyimim bulunuyor, full-stack katkı sağlayabilirim.",
                now.minusHours(20), now.minusHours(4), admin, admin);

        seedLogin(ayse, now.minusMinutes(80), "192.168.1.24");
        seedLogin(zeynep, now.minusMinutes(30), "192.168.1.31");
        seedLogin(mehmet, LocalDateTime.now().minusDays(1).withHour(20).withMinute(15), "192.168.1.42");

        log.info("Demo data seeded: 1 company admin, 5 job seekers, 7 postings, 6 applications, login history.");
        log.info("Demo accounts created: admin (ADMIN); ayse, mehmet, zeynep, can, deniz (JOB_SEEKER). "
                + "See README for the demo credentials.");
    }

    private JobSeeker createSeeker(Admin admin, String username, String firstName, String lastName,
                                   String email, String phone, City city, JobField field, int experienceYears,
                                   EducationLevel educationLevel, MilitaryStatus militaryStatus,
                                   String skills, String workExperience, String about, LocalDateTime createdAt) {
        JobSeeker seeker = jobSeekerRepository.save(JobSeeker.builder()
                .username(username)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone(phone)
                .city(city)
                .field(field)
                .experienceYears(experienceYears)
                .educationLevel(educationLevel)
                .militaryStatus(militaryStatus)
                .skills(skills)
                .workExperience(workExperience)
                .about(about)
                .passwordHash(passwordEncoder.encode(DEMO_SEEKER_PASSWORD))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .createdAt(createdAt)
                .build());

        fileStorageService.appendJobSeekerRecord(new JobSeekerFileRecord(
                seeker.getCreatedAt(),
                seeker.getId(),
                seeker.getUsername(),
                seeker.getFirstName(),
                seeker.getLastName(),
                seeker.getEmail(),
                seeker.getPhone(),
                seeker.getCity(),
                seeker.getField(),
                seeker.getExperienceYears(),
                seeker.getEducationLevel(),
                seeker.getMilitaryStatus(),
                seeker.getAccountStatus()));
        return seeker;
    }

    private JobPosting createPosting(Admin admin, String title, JobField field, City city,
                                     EmploymentType employmentType, int minExperience,
                                     EducationLevel requiredEducation, boolean militaryRequired,
                                     String skills, String description, String salaryMin, String salaryMax,
                                     PostingStatus status, LocalDateTime createdAt) {
        JobPosting posting = jobPostingRepository.save(JobPosting.builder()
                .title(title)
                .company(admin)
                .field(field)
                .city(city)
                .employmentType(employmentType)
                .minExperienceYears(minExperience)
                .requiredEducation(requiredEducation)
                .militaryRequired(militaryRequired)
                .skills(skills)
                .description(description)
                .salaryMin(new BigDecimal(salaryMin))
                .salaryMax(new BigDecimal(salaryMax))
                .status(status)
                .createdAt(createdAt)
                .build());

        fileStorageService.appendJobPostingRecord(new JobPostingFileRecord(
                posting.getCreatedAt(),
                posting.getId(),
                posting.getTitle(),
                admin.getCompanyName(),
                posting.getField(),
                posting.getCity(),
                posting.getEmploymentType(),
                posting.getMinExperienceYears(),
                posting.getRequiredEducation(),
                posting.isMilitaryRequired(),
                posting.getStatus(),
                posting.getSalaryMin(),
                posting.getSalaryMax()));

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.POSTING_CREATED)
                .actorUsername(admin.getUsername())
                .message("Yeni ilan yayınlandı: " + posting.getTitle() + " ("
                        + posting.getField().getLabel() + " · " + posting.getCity().getLabel() + ").")
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());
        return posting;
    }

    private void createApplication(JobSeeker seeker, JobPosting posting, String referenceNo,
                                   ApplicationStatus status, String coverLetter, LocalDateTime createdAt,
                                   LocalDateTime reviewedAt, Admin reviewer, Admin auditAdmin) {
        JobApplication application = jobApplicationRepository.save(JobApplication.builder()
                .referenceNo(referenceNo)
                .posting(posting)
                .applicant(seeker)
                .status(status)
                .coverLetter(coverLetter)
                .reviewedBy(reviewedAt != null ? reviewer : null)
                .reviewedAt(reviewedAt)
                .updatedAt(reviewedAt != null ? reviewedAt : createdAt)
                .createdAt(createdAt)
                .build());

        LocalDateTime occurredAt = reviewedAt != null ? reviewedAt : createdAt;
        fileStorageService.appendApplicationRecord(new JobApplicationFileRecord(
                occurredAt,
                application.getReferenceNo(),
                posting.getTitle(),
                seeker.getUsername(),
                status,
                coverLetter));

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.APPLICATION_SUBMITTED)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .referenceNo(referenceNo)
                .message("Başvuru yapıldı: " + posting.getTitle() + ".")
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());

        if (status != ApplicationStatus.PENDING && reviewedAt != null) {
            saveAudit(AuditEvent.builder()
                    .type(AuditEventType.APPLICATION_STATUS_CHANGED)
                    .actorUsername(auditAdmin.getUsername())
                    .jobSeeker(seeker)
                    .referenceNo(referenceNo)
                    .message("Başvuru durumu güncellendi: Bekliyor → " + status.getLabel()
                            + " (" + posting.getTitle() + ").")
                    .ipAddress("127.0.0.1")
                    .createdAt(reviewedAt)
                    .build());
        }
    }

    private void seedRegistrationAudit(JobSeeker seeker, LocalDateTime createdAt) {
        saveAudit(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message("Yeni iş arayan kaydı: " + seeker.getUsername())
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());
    }

    private void seedLogin(JobSeeker seeker, LocalDateTime loginAt, String ipAddress) {
        seeker.setLastLoginAt(loginAt);
        seeker.setLastLoginIp(ipAddress);
        jobSeekerRepository.save(seeker);

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message("İş arayan sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .createdAt(loginAt)
                .build());
    }

    private void saveAudit(AuditEvent event) {
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} jobSeekerId={} ref={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getJobSeeker() != null ? saved.getJobSeeker().getId() : "-",
                saved.getReferenceNo() != null ? saved.getReferenceNo() : "-",
                saved.getIpAddress() != null ? saved.getIpAddress() : "-",
                saved.getMessage());
    }
}
