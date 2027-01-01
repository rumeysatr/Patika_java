package com.patika.jobfinder.dto;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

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

    @NotNull(message = "Deneyim yılı zorunludur.")
    @Min(value = 0, message = "Deneyim yılı negatif olamaz.")
    @Max(value = 60, message = "Deneyim yılı en fazla 60 olabilir.")
    private Integer experienceYears;

    @NotNull(message = "Eğitim seviyesi zorunludur.")
    private EducationLevel educationLevel;

    @NotNull(message = "Askerlik durumu zorunludur.")
    private MilitaryStatus militaryStatus;

    @Size(max = 500, message = "Yetenekler en fazla 500 karakter olabilir.")
    private String skills;

    @Size(max = 1500, message = "İş deneyimi en fazla 1500 karakter olabilir.")
    private String workExperience;

    @Size(max = 500, message = "Hakkında en fazla 500 karakter olabilir.")
    private String about;

    @NotBlank(message = "Şifre zorunludur.")
    @Size(min = 8, max = 72, message = "Şifre 8-72 karakter olmalıdır.")
    private String password;

    @NotBlank(message = "Şifre tekrarı zorunludur.")
    private String confirmPassword;
}
