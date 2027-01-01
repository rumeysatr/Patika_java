package com.patika.onlinecv;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.service.CvScoreService;
import com.patika.onlinecv.service.document.CvDocumentService;
import com.patika.onlinecv.service.document.CvTextDocumentBuilder;
import com.patika.onlinecv.service.score.CvScoreSummary;

@SpringBootTest
@ActiveProfiles("test")
class CvScoreAndDocumentIntegrationTest {

    @Autowired
    private CvScoreService cvScoreService;
    @Autowired
    private CvDocumentService cvDocumentService;

    @Test
    void fullProfileScoresOneHundredInBothStrategies() {
        CvScoreSummary scores = cvScoreService.evaluate(completeUser());

        assertThat(scores.strength()).isEqualTo(100);
        assertThat(scores.completeness()).isEqualTo(100);
        assertThat(scores.strengthMissingItems()).isEmpty();
        assertThat(scores.completenessMissingItems()).isEmpty();
    }

    @Test
    void sparseAndExpiredProfileLosesPointsAndListsMissingItems() {
        CvUser user = CvUser.builder()
                .username("sparse")
                .firstName("Sade")
                .lastName("Profil")
                .email("sparse@test.local")
                .phone("")
                .city(City.ISTANBUL)
                .field(JobField.SOFTWARE)
                .headline(null)
                .experienceYears(0)
                .educationLevel(EducationLevel.BACHELOR)
                .schoolName(null)
                .departmentName(null)
                .militaryStatus(MilitaryStatus.DONE)
                .skills(null)
                .languages(null)
                .certificates(null)
                .workExperience(null)
                .summary(null)
                .passwordHash("x")
                .accountStatus(AccountStatus.ACTIVE)
                .kvkkConsent(true)
                .retentionPeriod(CvRetentionPeriod.SIX_MONTHS)
                .cvRetentionUntil(LocalDate.now().minusDays(2))
                .build();

        CvScoreSummary scores = cvScoreService.evaluate(user);

        assertThat(scores.strength()).isEqualTo(10);
        assertThat(scores.completeness()).isZero();
        assertThat(scores.strengthMissingItems()).contains(
                "Telefon numarası", "Kariyer başlığı", "CV özeti", "Deneyim yılı",
                "İş deneyimi açıklaması", "Okul adı", "Bölüm adı", "Yetenekler",
                "Yabancı dil", "Sertifikalar", "KVKK saklama süresi yenilenmeli");
        assertThat(scores.completenessMissingItems()).hasSize(8);
    }

    @Test
    void retentionStatusBoundariesFollowThirtyDayWindow() {
        LocalDate today = LocalDate.now();
        assertThat(RetentionStatus.from(today.plusDays(31), today)).isEqualTo(RetentionStatus.ACTIVE);
        assertThat(RetentionStatus.from(today.plusDays(30), today)).isEqualTo(RetentionStatus.EXPIRING_SOON);
        assertThat(RetentionStatus.from(today, today)).isEqualTo(RetentionStatus.EXPIRING_SOON);
        assertThat(RetentionStatus.from(today.minusDays(1), today)).isEqualTo(RetentionStatus.EXPIRED);
        assertThat(RetentionStatus.ACTIVE.isExpired()).isFalse();
        assertThat(RetentionStatus.EXPIRED.isExpired()).isTrue();
    }

    @Test
    void documentServiceBuildsReadableTextCv() {
        CvUser user = completeUser();
        String document = cvDocumentService.generate(user);

        assertThat(document).contains(
                "AYŞE YILMAZ",
                "Kıdemli Java Backend Developer",
                "İstanbul · 0532 111 22 33 · ayse@test.local",
                "ÖZET",
                "İŞ DENEYİMİ",
                "EĞİTİM",
                "Kocaeli Üniversitesi — Bilgisayar Mühendisliği (2021)",
                "YETENEKLER",
                "Java, Spring Boot, SQL",
                "YABANCI DİLLER",
                "SERTİFİKALAR",
                "ASKERLİK DURUMU",
                "Yapıldı");
        assertThat(cvDocumentService.fileName(user)).isEqualTo("cv-ayse.txt");
    }

    @Test
    void textDocumentBuilderHandlesSectionsAndEmptyValues() {
        String text = new CvTextDocumentBuilder()
                .heading("test kişi")
                .subheading(null)
                .line("İstanbul")
                .section("Deneyim")
                .paragraph("  5 yıl backend  ")
                .paragraph(null)
                .build();

        assertThat(text).contains("TEST KİŞİ\n", "İstanbul\n", "DENEYİM\n", "-----", "5 yıl backend\n");
    }

    private CvUser completeUser() {
        return CvUser.builder()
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
                .passwordHash("x")
                .accountStatus(AccountStatus.ACTIVE)
                .kvkkConsent(true)
                .retentionPeriod(CvRetentionPeriod.ONE_YEAR)
                .cvRetentionUntil(LocalDate.now().plusMonths(10))
                .build();
    }
}
