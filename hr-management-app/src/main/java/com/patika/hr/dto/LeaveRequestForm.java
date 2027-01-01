package com.patika.hr.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.patika.hr.domain.enums.LeaveType;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LeaveRequestForm {

    @NotNull(message = "İzin türü seçimi zorunludur.")
    private LeaveType type;

    @NotNull(message = "Başlangıç tarihi zorunludur.")
    @FutureOrPresent(message = "İzin başlangıcı bugün veya ileri bir tarih olmalıdır.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull(message = "Bitiş tarihi zorunludur.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir.")
    private String reason;
}
