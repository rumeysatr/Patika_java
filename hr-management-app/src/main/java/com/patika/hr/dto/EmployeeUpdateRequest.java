package com.patika.hr.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EmployeeUpdateRequest {

    @NotBlank(message = "Ad soyad zorunludur.")
    @Size(min = 3, max = 120, message = "Ad soyad 3-120 karakter olmalıdır.")
    private String fullName;

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    @NotNull(message = "Departman seçimi zorunludur.")
    private Department department;

    @NotBlank(message = "Pozisyon zorunludur.")
    @Size(max = 100, message = "Pozisyon en fazla 100 karakter olabilir.")
    private String position;

    @NotNull(message = "Çalışma türü seçimi zorunludur.")
    private EmploymentType employmentType;

    @NotNull(message = "Maaş zorunludur.")
    @DecimalMin(value = "0.00", message = "Maaş negatif olamaz.")
    @Digits(integer = 13, fraction = 2, message = "Maaş en fazla 2 ondalık basamak içerebilir.")
    private BigDecimal salary;

    @NotNull(message = "İşe giriş tarihi zorunludur.")
    @PastOrPresent(message = "İşe giriş tarihi gelecekte olamaz.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hireDate;
}
