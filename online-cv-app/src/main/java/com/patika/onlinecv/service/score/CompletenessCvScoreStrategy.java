package com.patika.onlinecv.service.score;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.CvScoreType;

/**
 * Section completeness score: eight key CV sections, each worth 12.5 points (rounded).
 */
@Component
public class CompletenessCvScoreStrategy implements CvScoreStrategy {

    private static final int SECTION_COUNT = 8;

    @Override
    public CvScoreType type() {
        return CvScoreType.COMPLETENESS;
    }

    @Override
    public CvScoreResult evaluate(CvUser user) {
        List<String> missing = new ArrayList<>();
        int present = 0;

        present += check(user.getPhone(), "Telefon numarası", missing);
        present += check(user.getHeadline(), "Kariyer başlığı", missing);
        present += check(user.getSummary(), "CV özeti", missing);
        present += check(user.getWorkExperience(), "İş deneyimi açıklaması", missing);
        present += check(user.getSchoolName(), "Okul adı", missing);
        present += check(user.getSkills(), "Yetenekler", missing);
        present += check(user.getLanguages(), "Yabancı dil", missing);
        present += check(user.getCertificates(), "Sertifikalar", missing);

        int score = (int) Math.round(present * 100.0 / SECTION_COUNT);
        return new CvScoreResult(score, List.copyOf(missing));
    }

    private int check(String value, String label, List<String> missing) {
        if (StringUtils.hasText(value)) {
            return 1;
        }
        missing.add(label);
        return 0;
    }
}
