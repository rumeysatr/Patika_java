package com.patika.jobfinder.dto;

import java.math.BigDecimal;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class JobPostingForm {

    @NotBlank(message = "İlan başlığı zorunludur.")
    @Size(min = 3, max = 150, message = "Başlık 3-150 karakter olmalıdır.")
    private String title;

    @NotNull(message = "Alan seçimi zorunludur.")
    private JobField field;

    @NotNull(message = "Şehir seçimi zorunludur.")
    private City city;

    @NotNull(message = "Çalışma türü seçimi zorunludur.")
    private EmploymentType employmentType;

    @NotNull(message = "Minimum deneyim zorunludur.")
    @Min(value = 0, message = "Minimum deneyim negatif olamaz.")
    @Max(value = 50, message = "Minimum deneyim en fazla 50 olabilir.")
    private Integer minExperienceYears;

    @NotNull(message = "Eğitim seviyesi zorunludur.")
    private EducationLevel requiredEducation;

    private boolean militaryRequired;

    @Size(max = 500, message = "Aranan yetenekler en fazla 500 karakter olabilir.")
    private String skills;

    @NotBlank(message = "İlan açıklaması zorunludur.")
    @Size(max = 2000, message = "Açıklama en fazla 2000 karakter olabilir.")
    private String description;

    @DecimalMin(value = "0.00", message = "Minimum maaş negatif olamaz.")
    @Digits(integer = 13, fraction = 2, message = "Maaş en fazla 2 ondalık basamak içerebilir.")
    private BigDecimal salaryMin;

    @DecimalMin(value = "0.00", message = "Maksimum maaş negatif olamaz.")
    @Digits(integer = 13, fraction = 2, message = "Maaş en fazla 2 ondalık basamak içerebilir.")
    private BigDecimal salaryMax;
}
