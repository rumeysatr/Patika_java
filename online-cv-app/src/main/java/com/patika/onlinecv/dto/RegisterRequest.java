package com.patika.onlinecv.dto;

import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Ad zorunludur.")
    @Size(min = 2, max = 60, message = "Ad 2-60 karakter olmalıdır.")
    private String firstName;

    @NotBlank(message = "Soyad zorunludur.")
    @Size(min = 2, max = 60, message = "Soyad 2-60 karakter olmalıdır.")
    private String lastName;

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Pattern(regexp = "^[A-Za-z0-9._-]{3,30}$",
            message = "Kullanıcı adı 3-30 karakter olmalı; harf, rakam, nokta, tire ve alt çizgi içerebilir.")
    private String username;

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    @NotBlank(message = "Telefon numarası zorunludur.")
    @Pattern(regexp = "^[0-9\\s()+.-]{10,20}$", message = "Geçerli bir telefon numarası giriniz.")
    private String phone;

    @NotNull(message = "Şehir seçimi zorunludur.")
    private City city;

    @NotNull(message = "Alan seçimi zorunludur.")
    private JobField field;

    @Size(max = 120, message = "Kariyer başlığı en fazla 120 karakter olabilir.")
    private String headline;

    @NotNull(message = "Deneyim yılı zorunludur.")
    @Min(value = 0, message = "Deneyim yılı negatif olamaz.")
    @Max(value = 60, message = "Deneyim yılı en fazla 60 olabilir.")
    private Integer experienceYears;

    @NotNull(message = "Eğitim seviyesi zorunludur.")
    private EducationLevel educationLevel;

    @Size(max = 150, message = "Okul adı en fazla 150 karakter olabilir.")
    private String schoolName;

    @Size(max = 120, message = "Bölüm adı en fazla 120 karakter olabilir.")
    private String departmentName;

    @Min(value = 1940, message = "Mezuniyet yılı 1940'tan küçük olamaz.")
    @Max(value = 2100, message = "Mezuniyet yılı 2100'den büyük olamaz.")
    private Integer graduationYear;

    @NotNull(message = "Askerlik durumu zorunludur.")
    private MilitaryStatus militaryStatus;

    @Size(max = 600, message = "Yetenekler en fazla 600 karakter olabilir.")
    private String skills;

    @Size(max = 300, message = "Yabancı diller en fazla 300 karakter olabilir.")
    private String languages;

    @Size(max = 400, message = "Sertifikalar en fazla 400 karakter olabilir.")
    private String certificates;

    @Size(max = 4000, message = "İş deneyimi en fazla 4000 karakter olabilir.")
    private String workExperience;

    @Size(max = 1500, message = "Özet en fazla 1500 karakter olabilir.")
    private String summary;

    @NotNull(message = "KVKK saklama süresi seçimi zorunludur.")
    private CvRetentionPeriod retentionPeriod;

    @AssertTrue(message = "KVKK aydınlatma metnini onaylamanız gerekir.")
    private boolean kvkkConsent;

    @NotBlank(message = "Şifre zorunludur.")
    @Size(min = 8, max = 72, message = "Şifre 8-72 karakter olmalıdır.")
    private String password;

    @NotBlank(message = "Şifre tekrarı zorunludur.")
    private String confirmPassword;
}
