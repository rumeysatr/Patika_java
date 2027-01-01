package com.patika.onlinecv.service.document;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.patika.onlinecv.domain.CvUser;

/**
 * Builds a downloadable plain-text CV for a user using {@link CvTextDocumentBuilder}.
 */
@Service
public class CvDocumentService {

    public String generate(CvUser user) {
        CvTextDocumentBuilder builder = new CvTextDocumentBuilder()
                .heading(user.getFullName())
                .subheading(user.getHeadline())
                .line(contactLine(user));

        if (StringUtils.hasText(user.getSummary())) {
            builder.section("Özet").paragraph(user.getSummary());
        }

        builder.section("İş Deneyimi");
        if (StringUtils.hasText(user.getWorkExperience())) {
            builder.paragraph(user.getWorkExperience());
        } else {
            builder.line(user.getExperienceYears() + " yıl deneyim");
        }

        builder.section("Eğitim");
        String school = StringUtils.hasText(user.getSchoolName()) ? user.getSchoolName() : "Okul bilgisi belirtilmedi";
        String department = StringUtils.hasText(user.getDepartmentName()) ? " — " + user.getDepartmentName() : "";
        String year = user.getGraduationYear() != null ? " (" + user.getGraduationYear() + ")" : "";
        builder.line(school + department + year);
        builder.line(user.getEducationLevel().getLabel());

        builder.section("Yetenekler").line(user.getSkills());
        builder.section("Yabancı Diller").line(user.getLanguages());
        builder.section("Sertifikalar").line(user.getCertificates());
        builder.section("Askerlik Durumu").line(user.getMilitaryStatus().getLabel());
        builder.section("İletişim").line(contactLine(user));

        return builder.build();
    }

    public String fileName(CvUser user) {
        return "cv-" + user.getUsername() + ".txt";
    }

    private String contactLine(CvUser user) {
        StringBuilder line = new StringBuilder();
        line.append(user.getCity().getLabel());
        if (StringUtils.hasText(user.getPhone())) {
            line.append(" · ").append(user.getPhone());
        }
        if (StringUtils.hasText(user.getEmail())) {
            line.append(" · ").append(user.getEmail());
        }
        return line.toString();
    }
}
