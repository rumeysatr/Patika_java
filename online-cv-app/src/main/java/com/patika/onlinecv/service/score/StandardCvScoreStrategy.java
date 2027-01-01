package com.patika.onlinecv.service.score;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.CvScoreType;
import com.patika.onlinecv.domain.enums.RetentionStatus;

/**
 * Weighted CV quality score: contact 15, headline 10, summary 10, experience 20,
 * education 15, skills 15, languages 5, certificates 5, valid KVKK retention 5.
 */
@Component
public class StandardCvScoreStrategy implements CvScoreStrategy {

    @Override
    public CvScoreType type() {
        return CvScoreType.STRENGTH;
    }

    @Override
    public CvScoreResult evaluate(CvUser user) {
        List<String> missing = new ArrayList<>();
        int score = 0;

        score += 5; // city is mandatory
        score += 5; // field is mandatory
        if (StringUtils.hasText(user.getPhone())) {
            score += 5;
        } else {
            missing.add("Telefon numarası");
        }

        if (StringUtils.hasText(user.getHeadline())) {
            score += 10;
        } else {
            missing.add("Kariyer başlığı");
        }

        if (StringUtils.hasText(user.getSummary())) {
            score += 10;
        } else {
            missing.add("CV özeti");
        }

        if (user.getExperienceYears() > 0) {
            score += 10;
        } else {
            missing.add("Deneyim yılı");
        }
        if (StringUtils.hasText(user.getWorkExperience())) {
            score += 10;
        } else {
            missing.add("İş deneyimi açıklaması");
        }

        if (StringUtils.hasText(user.getSchoolName())) {
            score += 8;
        } else {
            missing.add("Okul adı");
        }
        if (StringUtils.hasText(user.getDepartmentName())) {
            score += 7;
        } else {
            missing.add("Bölüm adı");
        }

        if (StringUtils.hasText(user.getSkills())) {
            score += 15;
        } else {
            missing.add("Yetenekler");
        }

        if (StringUtils.hasText(user.getLanguages())) {
            score += 5;
        } else {
            missing.add("Yabancı dil");
        }

        if (StringUtils.hasText(user.getCertificates())) {
            score += 5;
        } else {
            missing.add("Sertifikalar");
        }

        RetentionStatus retention = RetentionStatus.from(user.getCvRetentionUntil(), LocalDate.now());
        if (user.isKvkkConsent() && !retention.isExpired()) {
            score += 5;
        } else {
            missing.add("KVKK saklama süresi yenilenmeli");
        }

        return new CvScoreResult(Math.min(score, 100), List.copyOf(missing));
    }
}
