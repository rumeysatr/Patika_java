package com.patika.onlinecv.dto;

import com.patika.onlinecv.domain.enums.CvRetentionPeriod;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RetentionRenewRequest {

    @NotNull(message = "Yeni saklama süresi seçimi zorunludur.")
    private CvRetentionPeriod retentionPeriod;
}
