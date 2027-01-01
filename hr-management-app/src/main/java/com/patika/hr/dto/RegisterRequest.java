package com.patika.hr.dto;

import com.patika.hr.domain.enums.Department;

import jakarta.validation.constraints.Email;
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

    @NotBlank(message = "Ad soyad zorunludur.")
    @Size(min = 3, max = 120, message = "Ad soyad 3-120 karakter olmalıdır.")
    private String fullName;

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Pattern(regexp = "^[A-Za-z0-9._-]{3,30}$",
            message = "Kullanıcı adı 3-30 karakter olmalı; harf, rakam, nokta, tire ve alt çizgi içerebilir.")
    private String username;

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    @NotNull(message = "Departman seçimi zorunludur.")
    private Department department;

    @Size(max = 100, message = "Pozisyon en fazla 100 karakter olabilir.")
    private String position;

    @NotBlank(message = "Şifre zorunludur.")
    @Size(min = 8, max = 72, message = "Şifre 8-72 karakter olmalıdır.")
    private String password;

    @NotBlank(message = "Şifre tekrarı zorunludur.")
    private String confirmPassword;
}
