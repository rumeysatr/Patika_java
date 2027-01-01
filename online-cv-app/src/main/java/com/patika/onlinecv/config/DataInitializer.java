package com.patika.onlinecv.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.AuditEventRepository;
import com.patika.onlinecv.repository.CvUserRepository;
import com.patika.onlinecv.service.CvUserFileRecord;
import com.patika.onlinecv.service.FileStorageService;

/**
 * Creates demo accounts, CV profiles with different KVKK retention states and login history
 * on an empty database. Disable with {@code app.seed.enabled=false}.
 *
 * <p>Demo credentials (documented in README): admin / Admin123!, users / User123!</p>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");
    private static final String DEMO_ADMIN_PASSWORD = "Admin123!";
    private static final String DEMO_USER_PASSWORD = "User123!";

    private final AdminRepository adminRepository;
    private final CvUserRepository cvUserRepository;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public DataInitializer(AdminRepository adminRepository,
                           CvUserRepository cvUserRepository,
                           AuditEventRepository auditEventRepository,
                           PasswordEncoder passwordEncoder,
                           FileStorageService fileStorageService) {
        this.adminRepository = adminRepository;
        this.cvUserRepository = cvUserRepository;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminRepository.count() > 0 || cvUserRepository.count() > 0) {
            log.info("Database already contains data; demo seed skipped.");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();
        LocalDateTime tenDaysAgo = now.minusDays(10);

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Patika İK Ekibi")
                .email("admin@patikacv.local")
                .companyName("Patika Teknoloji A.Ş.")
                .title("İnsan Kaynakları Uzmanı")
                .passwordHash(passwordEncoder.encode(DEMO_ADMIN_PASSWORD))
                .enabled(true)
                .createdAt(tenDaysAgo)
                .build());

        CvUser ayse = createUser(admin, "ayse", "Ayşe", "Yılmaz", "ayse.yilmaz@example.com",
                "0532 111 22 33", City.ISTANBUL, JobField.SOFTWARE, "Kıdemli Java Backend Developer",
                5, EducationLevel.BACHELOR, "Kocaeli Üniversitesi", "Bilgisayar Mühendisliği", 2021,
                MilitaryStatus.DONE, "Java, Spring Boot, SQL, Docker", "İngilizce (B2)",
                "Oracle Java SE 11, AWS Cloud Practitioner",
                "2021-2026 arasında e-ticaret ve bankacılık projelerinde Java backend geliştirdi; "
                        + "REST API tasarımı, veritabanı modelleme ve kod inceleme süreçlerinde görev aldı.",
                "Temiz kod, test otomasyonu ve ölçeklenebilir servis tasarımına odaklanan bir backend geliştirici.",
                CvRetentionPeriod.ONE_YEAR, today.plusMonths(10), tenDaysAgo);

        CvUser mehmet = createUser(admin, "mehmet", "Mehmet", "Demir", "mehmet.demir@example.com",
                "0533 222 33 44", City.ANKARA, JobField.DATA, "Veri Analisti",
                3, EducationLevel.BACHELOR, "Ankara Üniversitesi", "İstatistik", 2023,
                MilitaryStatus.DEFERRED, "Python, SQL, Pandas, Power BI", "İngilizce (B1)",
                null,
                "3 yıl boyunca perakende verileri üzerinde raporlama, veri temizleme ve tahmin modelleri geliştirdi.",
                "Veriyi anlaşılır içgörülere dönüştürmeyi ve görselleştirmeyi seviyor.",
                CvRetentionPeriod.SIX_MONTHS, today.plusDays(18), tenDaysAgo.plusHours(1));

        CvUser zeynep = createUser(admin, "zeynep", "Zeynep", "Kaya", "zeynep.kaya@example.com",
                "0534 333 44 55", City.ISTANBUL, JobField.PRODUCT, "Ürün Yöneticisi",
                7, EducationLevel.MASTER, "Boğaziçi Üniversitesi", "İşletme", 2019,
                MilitaryStatus.EXEMPT, "Ürün Yönetimi, Agile, Jira, Roadmap", "İngilizce (C1), Almanca (A2)",
                "SAFe Product Owner",
                "7 yıl boyunca mobil uygulama ve SaaS ürünlerinde ürün yöneticisi olarak çalıştı; "
                        + "yol haritası, paydaş yönetimi ve kullanıcı araştırması süreçlerini yönetti.",
                "Kullanıcı odaklı ürün keşfi ve veriye dayalı karar alma konusunda deneyimli.",
                CvRetentionPeriod.TWO_YEARS, today.plusMonths(20), tenDaysAgo.plusHours(2));

        CvUser can = createUser(admin, "can", "Can", "Öztürk", "can.ozturk@example.com",
                "0535 444 55 66", City.IZMIR, JobField.SOFTWARE, "Frontend Developer",
                1, EducationLevel.ASSOCIATE, "İzmir Meslek Yüksekokulu", "Bilgisayar Programcılığı", 2024,
                MilitaryStatus.DONE, "JavaScript, HTML, CSS, Git", null, null,
                "1 yıl boyunca küçük işletmeler için tanıtım siteleri ve arayüz geliştirdi.",
                "Frontend geliştirmeye başlamak ve React ekosisteminde ilerlemek istiyor.",
                CvRetentionPeriod.SIX_MONTHS, today.minusDays(12), tenDaysAgo.plusHours(3));

        CvUser deniz = createUser(admin, "deniz", "Deniz", "Arslan", "deniz.arslan@example.com",
                "0536 555 66 77", City.BURSA, JobField.DESIGN, "UI/UX Tasarımcı",
                4, EducationLevel.BACHELOR, "Uludağ Üniversitesi", "Grafik Tasarım", 2022,
                MilitaryStatus.NOT_DONE, "Figma, UI/UX, Prototipleme", "İngilizce (B2)",
                "Google UX Design",
                "4 yıl boyunca kurumsal web uygulamaları için arayüz ve kullanıcı deneyimi tasarladı.",
                "Tasarım sistemleri ve erişilebilirlik konularına ilgili.",
                CvRetentionPeriod.ONE_YEAR, today.plusMonths(6), tenDaysAgo.plusHours(4));

        seedLogin(ayse, now.minusMinutes(75), "192.168.1.24");
        seedLogin(zeynep, now.minusMinutes(25), "192.168.1.31");
        seedLogin(mehmet, LocalDateTime.now().minusDays(1).withHour(20).withMinute(15), "192.168.1.42");

        log.info("Demo data seeded: 1 HR admin, 5 CV users (3 valid, 1 expiring soon, 1 expired), login history.");
        log.info("Demo accounts created: admin (ADMIN); ayse, mehmet, zeynep, can, deniz (USER). "
                + "See README for the demo credentials.");
    }

    private CvUser createUser(Admin admin, String username, String firstName, String lastName, String email,
                              String phone, City city, JobField field, String headline, int experienceYears,
                              EducationLevel educationLevel, String schoolName, String departmentName,
                              Integer graduationYear, MilitaryStatus militaryStatus, String skills,
                              String languages, String certificates, String workExperience, String summary,
                              CvRetentionPeriod retentionPeriod, LocalDate retentionUntil, LocalDateTime createdAt) {
        CvUser user = cvUserRepository.save(CvUser.builder()
                .username(username)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone(phone)
                .city(city)
                .field(field)
                .headline(headline)
                .experienceYears(experienceYears)
                .educationLevel(educationLevel)
                .schoolName(schoolName)
                .departmentName(departmentName)
                .graduationYear(graduationYear)
                .militaryStatus(militaryStatus)
                .skills(skills)
                .languages(languages)
                .certificates(certificates)
                .workExperience(workExperience)
                .summary(summary)
                .passwordHash(passwordEncoder.encode(DEMO_USER_PASSWORD))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .kvkkConsent(true)
                .consentAt(createdAt)
                .retentionPeriod(retentionPeriod)
                .cvRetentionUntil(retentionUntil)
                .cvUpdatedAt(createdAt)
                .admin(admin)
                .createdAt(createdAt)
                .build());

        fileStorageService.appendCvUserRecord(new CvUserFileRecord(
                user.getCreatedAt(),
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getCity(),
                user.getField(),
                user.getHeadline(),
                user.getExperienceYears(),
                user.getEducationLevel(),
                user.getSchoolName(),
                user.getMilitaryStatus(),
                user.getRetentionPeriod(),
                user.getCvRetentionUntil(),
                user.isKvkkConsent(),
                user.getAccountStatus()));

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("Yeni CV kullanıcısı kaydı: " + user.getUsername()
                        + ". KVKK saklama: " + user.getCvRetentionUntil() + ".")
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());
        return user;
    }

    private void seedLogin(CvUser user, LocalDateTime loginAt, String ipAddress) {
        user.setLastLoginAt(loginAt);
        user.setLastLoginIp(ipAddress);
        cvUserRepository.save(user);

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("Kullanıcı sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .createdAt(loginAt)
                .build());
    }

    private void saveAudit(AuditEvent event) {
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} userId={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getCvUser() != null ? saved.getCvUser().getId() : "-",
                saved.getIpAddress() != null ? saved.getIpAddress() : "-",
                saved.getMessage());
    }
}
